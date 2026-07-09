import 'dart:convert';
import 'package:flutter/foundation.dart';
import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/api/api_client.dart';
import '../../../core/storage/secure_storage.dart';

enum AuthStatus { initial, loading, authenticated, unauthenticated, error }

class AuthState {
  final AuthStatus status;
  final String? errorMessage;
  
  AuthState({required this.status, this.errorMessage});
  
  factory AuthState.initial() => AuthState(status: AuthStatus.initial);
  factory AuthState.loading() => AuthState(status: AuthStatus.loading);
  factory AuthState.authenticated() => AuthState(status: AuthStatus.authenticated);
  factory AuthState.unauthenticated() => AuthState(status: AuthStatus.unauthenticated);
  factory AuthState.error(String msg) => AuthState(status: AuthStatus.error, errorMessage: msg);
}

class AuthNotifier extends Notifier<AuthState> {
  @override
  AuthState build() {
    _checkAuthStatus();
    return AuthState.initial();
  }

  Dio get _dio => ref.read(apiClientProvider);
  SecureStorage get _secureStorage => ref.read(secureStorageProvider);

  bool _isTokenExpired(String token) {
    try {
      final parts = token.split('.');
      if (parts.length != 3) return true;
      final payload = parts[1];
      final normalized = base64Url.normalize(payload);
      final resp = utf8.decode(base64Url.decode(normalized));
      final map = jsonDecode(resp) as Map<String, dynamic>;
      if (map.containsKey('exp')) {
        final exp = map['exp'] as int;
        final expiryDate = DateTime.fromMillisecondsSinceEpoch(exp * 1000);
        return DateTime.now().isAfter(expiryDate);
      }
      return true;
    } catch (_) {
      return true;
    }
  }

  Future<void> _checkAuthStatus() async {
    final token = await _secureStorage.getToken();
    if (token != null && token.isNotEmpty) {
      if (_isTokenExpired(token)) {
        await logout(message: 'Session expired');
      } else {
        state = AuthState.authenticated();
      }
    } else {
      state = AuthState.unauthenticated();
    }
  }

  Future<bool> login(String email, String password) async {
    state = AuthState.loading();
    try {
      final response = await _dio.post('/v1/auth/login', data: {
        'email': email,
        'password': password,
      });

      if (response.statusCode == 200) {
        final data = response.data['data'];
        final token = data['accessToken'];
        if (token != null) {
          await _secureStorage.saveToken(token);
          state = AuthState.authenticated();
          
          final fcmToken = await _secureStorage.getFcmToken();
          if (fcmToken != null) {
            await updateFcmToken(fcmToken);
          }
          
          return true;
        }
      }
      state = AuthState.error('Invalid response from server');
      return false;
    } on DioException catch (e) {
      String msg = 'Login failed';
      if (e.response != null && e.response?.data != null) {
        if (e.response?.data is Map) {
          msg = e.response?.data['message'] ?? msg;
        } else {
          msg = 'Server returned ${e.response?.statusCode}: ${e.response?.statusMessage}';
        }
      } else if (e.type == DioExceptionType.connectionError || e.type == DioExceptionType.connectionTimeout) {
        msg = 'Connection error. Please try again.';
      }
      state = AuthState.error(msg);
      return false;
    } catch (e) {
      state = AuthState.error('An unexpected error occurred');
      return false;
    }
  }

  Future<void> logout({String? message}) async {
    await _secureStorage.deleteToken();
    state = AuthState(status: AuthStatus.unauthenticated, errorMessage: message);
  }

  Future<void> updateFcmToken(String fcmToken) async {
    try {
      await _dio.post('/v1/users/device-token', data: {'fcmToken': fcmToken});
      await _secureStorage.saveFcmToken(fcmToken);
    } catch (e) {
      debugPrint('Failed to update FCM token: $e');
    }
  }
}

final authProvider = NotifierProvider<AuthNotifier, AuthState>(() {
  return AuthNotifier();
});
