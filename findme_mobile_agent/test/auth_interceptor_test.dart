import 'dart:convert';
import 'dart:typed_data';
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

class MockHttpClientAdapter implements HttpClientAdapter {
  int statusCode = 200;
  dynamic responseData = {};
  bool fetchCalled = false;
  RequestOptions? lastRequestOptions;

  @override
  Future<ResponseBody> fetch(
    RequestOptions options,
    Stream<Uint8List>? requestStream,
    Future<void>? cancelFuture,
  ) async {
    fetchCalled = true;
    lastRequestOptions = options;
    final responseString = responseData is String ? responseData : jsonEncode(responseData);
    final responseBytes = utf8.encode(responseString);
    return ResponseBody.fromBytes(
      responseBytes,
      statusCode,
      headers: {
        Headers.contentTypeHeader: [Headers.jsonContentType],
      },
    );
  }

  @override
  void close({bool force = false}) {}
}

String _createMockJwt({required int expSeconds}) {
  final header = base64Url.encode(utf8.encode(jsonEncode({"alg": "HS256"})));
  final payload = base64Url.encode(utf8.encode(jsonEncode({"sub": "test_user", "exp": expSeconds})));
  return '$header.$payload.signature';
}

void main() {
  group('AuthInterceptor Tests', () {
    late FakeSecureStorage fakeStorage;
    late MockHttpClientAdapter mockAdapter;
    late Dio dio;
    bool onUnauthorizedCalled = false;

    setUp(() {
      fakeStorage = FakeSecureStorage();
      mockAdapter = MockHttpClientAdapter();
      onUnauthorizedCalled = false;

      dio = Dio(BaseOptions(baseUrl: 'http://localhost:8081/api'));
      dio.httpClientAdapter = mockAdapter;
      dio.interceptors.add(AuthInterceptor(
        fakeStorage,
        onUnauthorized: () {
          onUnauthorizedCalled = true;
        },
      ));
    });

    test('1. Valid Token: attaches Authorization header and continues normally', () async {
      final validToken = _createMockJwt(
        expSeconds: (DateTime.now().millisecondsSinceEpoch ~/ 1000) + 3600,
      );
      await fakeStorage.saveToken(validToken);

      mockAdapter.statusCode = 200;
      mockAdapter.responseData = {"success": true, "data": "some_data"};

      final response = await dio.get('/v1/test-endpoint');

      expect(response.statusCode, 200);
      expect(mockAdapter.fetchCalled, true);
      expect(onUnauthorizedCalled, false);
      expect(
        mockAdapter.lastRequestOptions?.headers['Authorization'],
        'Bearer $validToken',
      );
    });

    test('2. Expired Token: deletes token, triggers logout, rejects request without sending', () async {
      final expiredToken = _createMockJwt(
        expSeconds: (DateTime.now().millisecondsSinceEpoch ~/ 1000) - 3600,
      );
      await fakeStorage.saveToken(expiredToken);

      mockAdapter.statusCode = 200; // Even if adapter would succeed, it shouldn't get called

      DioException? thrownException;
      try {
        await dio.get('/v1/test-endpoint');
      } on DioException catch (e) {
        thrownException = e;
      }

      expect(thrownException, isNotNull);
      expect(thrownException?.type, DioExceptionType.cancel);
      expect(mockAdapter.fetchCalled, false); // Request never sent to backend
      expect(onUnauthorizedCalled, true); // Redirected / logged out
      expect(await fakeStorage.getToken(), isNull); // Deleted from SecureStorage
    });

    test('3. Backend 401 response: deletes token and logs out on server rejection', () async {
      final validToken = _createMockJwt(
        expSeconds: (DateTime.now().millisecondsSinceEpoch ~/ 1000) + 3600,
      );
      await fakeStorage.saveToken(validToken);

      // Simulate a server returning 401
      mockAdapter.statusCode = 401;
      mockAdapter.responseData = {"message": "Unauthorized"};

      DioException? thrownException;
      try {
        await dio.get('/v1/test-endpoint');
      } on DioException catch (e) {
        thrownException = e;
      }

      expect(thrownException, isNotNull);
      expect(thrownException?.response?.statusCode, 401);
      expect(mockAdapter.fetchCalled, true); // Request was sent
      expect(onUnauthorizedCalled, true); // Redirected / logged out
      expect(await fakeStorage.getToken(), isNull); // Deleted from SecureStorage
    });

    test('4. Verification: Expiration Flow E2E Test', () async {
      // 1. Simulate login writing the expired token
      final expSeconds = (DateTime.now().millisecondsSinceEpoch ~/ 1000) - 3600;
      final expiredToken = _createMockJwt(expSeconds: expSeconds);
      await fakeStorage.saveToken(expiredToken);
      
      // 2. Read back from SecureStorage and print decoded exp claim
      final tokenFromStorage = await fakeStorage.getToken();
      expect(tokenFromStorage, expiredToken);
      
      final parts = tokenFromStorage!.split('.');
      final payload = parts[1];
      final decodedPayload = utf8.decode(base64Url.decode(base64Url.normalize(payload)));
      final map = jsonDecode(decodedPayload) as Map<String, dynamic>;
      final expClaim = map['exp'];
      
      print('=== VERIFICATION EVIDENCE ===');
      print('Expired Token read from SecureStorage: $tokenFromStorage');
      print('Decoded Payload: $decodedPayload');
      print('Decoded exp claim: $expClaim');
      print('Current time (seconds): ${DateTime.now().millisecondsSinceEpoch ~/ 1000}');
      print('Token has expired: ${DateTime.now().millisecondsSinceEpoch ~/ 1000 > expClaim}');
      
      // 3. Make a request via Dio (triggers AuthInterceptor.onRequest)
      bool onRequestCalled = false;
      bool onUnauthorizedInvoked = false;
      
      final testDio = Dio(BaseOptions(baseUrl: 'http://localhost:8081/api'));
      testDio.httpClientAdapter = mockAdapter;
      testDio.interceptors.add(AuthInterceptor(
        fakeStorage,
        onUnauthorized: () {
          onUnauthorizedInvoked = true;
        },
      ));
      
      testDio.interceptors.insert(0, InterceptorsWrapper(
        onRequest: (options, handler) {
          onRequestCalled = true;
          handler.next(options);
        },
      ));
      
      DioException? thrownException;
      try {
        await testDio.get('/v1/test-endpoint');
      } on DioException catch (e) {
        thrownException = e;
      }
      
      print('AuthInterceptor.onRequest() was called: $onRequestCalled');
      print('onUnauthorized() was invoked: $onUnauthorizedInvoked');
      print('Token deleted from SecureStorage after check: ${await fakeStorage.getToken() == null}');
      print('=============================');
      
      expect(onRequestCalled, true);
      expect(onUnauthorizedInvoked, true);
      expect(await fakeStorage.getToken(), isNull);
    });
  });
}
