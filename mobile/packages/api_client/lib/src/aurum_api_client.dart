import 'package:dio/dio.dart';
import 'package:core_domain/core_domain.dart';

class AurumApiClient {
  final Dio dio;
  final String baseUrl;

  AurumApiClient({
    Dio? dio,
    this.baseUrl = 'http://localhost:8080/api/v1',
  }) : dio = dio ??
            Dio(BaseOptions(
              baseUrl: baseUrl,
              connectTimeout: const Duration(seconds: 10),
              receiveTimeout: const Duration(seconds: 10),
              headers: {
                'Content-Type': 'application/json',
                'Accept': 'application/json',
              },
            ));

  void setAuthToken(String? token) {
    if (token != null && token.isNotEmpty) {
      dio.options.headers['Authorization'] = 'Bearer $token';
    } else {
      dio.options.headers.remove('Authorization');
    }
  }

  void clearAuthToken() {
    dio.options.headers.remove('Authorization');
  }

  /// Fetch dynamic tenant configuration by tenant code or domain
  Future<TenantConfig> getTenantConfig(String tenantCode) async {
    try {
      final response = await dio.get('/public/tenants/config/$tenantCode');
      if (response.statusCode == 200 && response.data['data'] != null) {
        return TenantConfig.fromJson(response.data['data'] as Map<String, dynamic>);
      }
      return TenantConfig.demo();
    } catch (_) {
      // Fallback to demo configuration if backend offline
      return TenantConfig.demo();
    }
  }

  /// Request customer OTP
  Future<Map<String, dynamic>> sendCustomerOtp({
    required String phone,
    required String tenantCode,
  }) async {
    final response = await dio.post(
      '/auth/customer/otp/send',
      data: {
        'phone': phone,
        'tenantCode': tenantCode,
      },
    );
    return response.data as Map<String, dynamic>;
  }

  /// Verify customer OTP and receive AuthSession
  Future<AuthSession> verifyCustomerOtp({
    required String phone,
    required String otp,
    required String tenantCode,
  }) async {
    final response = await dio.post(
      '/auth/customer/otp/verify',
      data: {
        'phone': phone,
        'otp': otp,
        'tenantCode': tenantCode,
      },
    );
    final data = response.data['data'] as Map<String, dynamic>;
    final session = AuthSession.fromJson(data);
    setAuthToken(session.accessToken);
    return session;
  }

  /// Staff username/phone + password authentication
  Future<AuthSession> loginStaff({
    required String usernameOrPhone,
    required String password,
    required String tenantCode,
  }) async {
    final response = await dio.post(
      '/auth/staff/login',
      data: {
        'usernameOrPhone': usernameOrPhone,
        'password': password,
        'tenantCode': tenantCode,
      },
    );
    final data = response.data['data'] as Map<String, dynamic>;
    final session = AuthSession.fromJson(data);
    setAuthToken(session.accessToken);
    return session;
  }

  /// Refresh expired JWT
  Future<AuthSession> refreshToken(String refreshToken) async {
    final response = await dio.post(
      '/auth/token/refresh',
      data: {
        'refreshToken': refreshToken,
      },
    );
    final data = response.data['data'] as Map<String, dynamic>;
    final session = AuthSession.fromJson(data);
    setAuthToken(session.accessToken);
    return session;
  }

  /// Register device for push notifications
  Future<bool> registerDevice({
    required String fcmToken,
    required String deviceType,
    required String deviceId,
  }) async {
    try {
      final response = await dio.post(
        '/auth/device/register',
        data: {
          'fcmToken': fcmToken,
          'deviceType': deviceType,
          'deviceId': deviceId,
        },
      );
      return response.statusCode == 200;
    } catch (_) {
      return false;
    }
  }
}
