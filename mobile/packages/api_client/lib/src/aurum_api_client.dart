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
            ));

  Future<TenantConfig> getTenantConfig(String tenantCode) async {
    try {
      final response = await dio.get('/public/tenants/$tenantCode');
      if (response.statusCode == 200 && response.data['data'] != null) {
        return TenantConfig.fromJson(response.data['data'] as Map<String, dynamic>);
      }
      return TenantConfig.demo();
    } catch (_) {
      return TenantConfig.demo();
    }
  }
}
