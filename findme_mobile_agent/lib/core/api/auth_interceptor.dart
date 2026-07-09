import 'dart:convert';
// ignore_for_file: avoid_print
import 'package:dio/dio.dart';
import '../storage/secure_storage.dart';

class AuthInterceptor extends Interceptor {
  final SecureStorage _secureStorage;
  final void Function()? onUnauthorized;

  AuthInterceptor(this._secureStorage, {this.onUnauthorized});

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

  @override
  Future<void> onRequest(RequestOptions options, RequestInterceptorHandler handler) async {
    print('[DEBUG AuthInterceptor] onRequest path: ${options.path}');
    // Exclude auth routes from requiring a token
    if (!options.path.contains('/auth/login')) {
      try {
        final token = await _secureStorage.getToken();
        print('[DEBUG AuthInterceptor] Token from secure storage: $token');
        if (token != null) {
          if (_isTokenExpired(token)) {
            print('[DEBUG AuthInterceptor] Token expired before request. Deleting and logging out.');
            await _secureStorage.deleteToken();
            onUnauthorized?.call();
            handler.reject(DioException(
              requestOptions: options,
              error: 'JWT token has expired',
              type: DioExceptionType.cancel,
            ));
            return;
          }
          options.headers['Authorization'] = 'Bearer $token';
          print('[DEBUG AuthInterceptor] Authorization header added: Bearer $token');
        } else {
          print('[DEBUG AuthInterceptor] Token is null! Authorization header NOT added.');
        }
      } catch (e, stack) {
        print('[DEBUG AuthInterceptor] Exception reading token from secure storage: $e');
        print(stack);
      }
    } else {
      print('[DEBUG AuthInterceptor] Skipping token addition for auth endpoint');
    }
    super.onRequest(options, handler);
  }

  @override
  void onError(DioException err, ErrorInterceptorHandler handler) async {
    print('[DEBUG AuthInterceptor] onError: ${err.message}, status code: ${err.response?.statusCode}');
    if (err.response?.statusCode == 401) {
      print('[DEBUG AuthInterceptor] 401 Unauthorized received. Clearing token and logging out.');
      await _secureStorage.deleteToken();
      onUnauthorized?.call();
    }
    super.onError(err, handler);
  }
}
