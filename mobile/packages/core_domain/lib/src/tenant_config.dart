import 'package:meta/meta.dart';

@immutable
class TenantConfig {
  final String id;
  final String code;
  final String name;
  final String? logoUrl;
  final String primaryColorHex;
  final String accentColorHex;
  final String supportPhone;
  final String supportEmail;

  const TenantConfig({
    required this.id,
    required this.code,
    required this.name,
    this.logoUrl,
    this.primaryColorHex = '#D4AF37',
    this.accentColorHex = '#B8860B',
    this.supportPhone = '+91 98765 43210',
    this.supportEmail = 'support@aurum.dev',
  });

  factory TenantConfig.demo() {
    return const TenantConfig(
      id: '00000000-0000-0000-0000-000000000001',
      code: 'demo-jewellers',
      name: 'Demo Jewellers & Co',
      primaryColorHex: '#D4AF37',
      accentColorHex: '#B8860B',
    );
  }

  factory TenantConfig.fromJson(Map<String, dynamic> json) {
    return TenantConfig(
      id: json['id'] as String? ?? '',
      code: json['code'] as String? ?? '',
      name: json['name'] as String? ?? '',
      logoUrl: json['logoUrl'] as String?,
      primaryColorHex: json['primaryColorHex'] as String? ?? '#D4AF37',
      accentColorHex: json['accentColorHex'] as String? ?? '#B8860B',
      supportPhone: json['supportPhone'] as String? ?? '+91 98765 43210',
      supportEmail: json['supportEmail'] as String? ?? 'support@aurum.dev',
    );
  }

  Map<String, dynamic> toJson() {
    return {
      'id': id,
      'code': code,
      'name': name,
      'logoUrl': logoUrl,
      'primaryColorHex': primaryColorHex,
      'accentColorHex': accentColorHex,
      'supportPhone': supportPhone,
      'supportEmail': supportEmail,
    };
  }
}
