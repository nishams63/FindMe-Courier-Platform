// ignore_for_file: avoid_print
import 'package:flutter_test/flutter_test.dart';
import 'package:dio/dio.dart';
import 'package:findme_mobile_agent/core/api/auth_interceptor.dart';
import 'package:findme_mobile_agent/core/storage/secure_storage.dart';

class FakeSecureStorage implements SecureStorage {
  final Map<String, String> _map = {};

  @override
  Future<void> saveToken(String token) async {
    _map['jwt_token'] = token;
  }

  @override
  Future<String?> getToken() async {
    return _map['jwt_token'];
  }

  @override
  Future<void> deleteToken() async {
    _map.remove('jwt_token');
  }

  @override
  Future<void> saveFcmToken(String token) async {
    _map['fcm_token'] = token;
  }

  @override
  Future<String?> getFcmToken() async {
    return _map['fcm_token'];
  }
}

void main() {
  test('Test Auth Flow and Interceptor', () async {
    final fakeStorage = FakeSecureStorage();

    // Let's configure the dio instance manually with the AuthInterceptor using fakeStorage
    final dio = Dio(
      BaseOptions(
        baseUrl: 'http://localhost:8081/api',
        connectTimeout: const Duration(seconds: 15),
        receiveTimeout: const Duration(seconds: 15),
      ),
    );
    dio.interceptors.add(AuthInterceptor(fakeStorage));
    dio.interceptors.add(LogInterceptor(
      request: true,
      requestHeader: true,
      requestBody: true,
      responseHeader: true,
      responseBody: true,
      error: true,
    ));

    // Try logging in
    print('--- Attempting Login ---');
    final loginRes = await dio.post('/v1/auth/login', data: {
      'email': 'agent@findme.com',
      'password': 'Admin@123',
    });

    expect(loginRes.statusCode, 200);
    final token = loginRes.data['data']['accessToken'];
    print('Login success! Token: $token');
    await fakeStorage.saveToken(token);

    // Try fetching parcels
    print('--- Attempting GET /v1/parcels ---');
    try {
      final parcelsRes = await dio.get('/v1/parcels', queryParameters: {
        'status': 'OUT_FOR_DELIVERY',
        'size': 100,
      });
      print('GET success! Status: ${parcelsRes.statusCode}');
      expect(parcelsRes.statusCode, 200);
    } on DioException catch (e) {
      print('GET failed! Status: ${e.response?.statusCode}, Message: ${e.message}');
      print('Response Data: ${e.response?.data}');
      fail('GET /v1/parcels returned 401 or error');
    }
  });
}
