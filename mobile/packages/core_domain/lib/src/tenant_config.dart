import 'package:meta/meta.dart';

@immutable
class TenantConfig {
  final String id;
  final String code;
  final String name;
  final String displayName;
  final String? logoUrl;
  final String? iconUrl;
  final String? splashUrl;
  final String primaryColorHex;
  final String secondaryColorHex;
  final String accentColorHex;
  final String supportPhone;
  final String supportEmail;
  final String? whatsappNumber;
  final String currency;
  final String defaultLanguage;
  final Map<String, bool> features;

  const TenantConfig({
    required this.id,
    required this.code,
    required this.name,
    String? displayName,
    this.logoUrl,
    this.iconUrl,
    this.splashUrl,
    this.primaryColorHex = '#D4AF37',
    this.secondaryColorHex = '#996515',
    this.accentColorHex = '#B8860B',
    this.supportPhone = '+91 98765 43210',
    this.supportEmail = 'support@aurum.dev',
    this.whatsappNumber,
    this.currency = 'INR',
    this.defaultLanguage = 'en',
    this.features = const {
      'schemes': true,
      'digi_gold': true,
      'e_commerce': true,
      'loyalty': true,
      'agent_network': true,
      'rate_protection': true,
      'custom_orders': true,
      'old_gold_exchange': true,
      'home_try_on': false,
      'pos_billing': true,
      'daily_rates': true,
      'kyc_verification': true,
    },
  }) : displayName = displayName ?? name;

  bool isFeatureEnabled(String featureKey) {
    return features[featureKey] ?? false;
  }

  factory TenantConfig.demo() {
    return const TenantConfig(
      id: '00000000-0000-0000-0000-000000000001',
      code: 'demo-jewellers',
      name: 'Demo Jewellers & Co',
      displayName: 'Demo Jewellers & Co',
      primaryColorHex: '#D4AF37',
      secondaryColorHex: '#996515',
      accentColorHex: '#B8860B',
      features: {
        'schemes': true,
        'digi_gold': true,
        'e_commerce': true,
        'loyalty': true,
        'agent_network': true,
        'rate_protection': true,
        'custom_orders': true,
        'old_gold_exchange': true,
        'home_try_on': false,
        'pos_billing': true,
        'daily_rates': true,
        'kyc_verification': true,
      },
    );
  }

  factory TenantConfig.fromJson(Map<String, dynamic> json) {
    final rawFeatures = json['features'];
    final Map<String, bool> parsedFeatures = {};
    if (rawFeatures is Map) {
      rawFeatures.forEach((k, v) {
        if (v is bool) {
          parsedFeatures[k.toString()] = v;
        } else if (v != null) {
          parsedFeatures[k.toString()] = v.toString().toLowerCase() == 'true';
        }
      });
    }

    return TenantConfig(
      id: json['tenantId'] as String? ?? json['id'] as String? ?? '',
      code: json['code'] as String? ?? '',
      name: json['name'] as String? ?? '',
      displayName: json['displayName'] as String? ?? json['name'] as String? ?? '',
      logoUrl: json['logoUrl'] as String?,
      iconUrl: json['iconUrl'] as String?,
      splashUrl: json['splashUrl'] as String?,
      primaryColorHex: json['primaryColor'] as String? ?? json['primaryColorHex'] as String? ?? '#D4AF37',
      secondaryColorHex: json['secondaryColor'] as String? ?? json['secondaryColorHex'] as String? ?? '#996515',
      accentColorHex: json['accentColor'] as String? ?? json['accentColorHex'] as String? ?? '#B8860B',
      supportPhone: json['supportPhone'] as String? ?? '+91 98765 43210',
      supportEmail: json['supportEmail'] as String? ?? 'support@aurum.dev',
      whatsappNumber: json['whatsappNumber'] as String?,
      currency: json['currency'] as String? ?? 'INR',
      defaultLanguage: json['defaultLanguage'] as String? ?? 'en',
      features: parsedFeatures.isNotEmpty ? parsedFeatures : const {
        'schemes': true,
        'digi_gold': true,
        'e_commerce': true,
        'loyalty': true,
        'agent_network': true,
        'pos_billing': true,
      },
    );
  }

  Map<String, dynamic> toJson() {
    return {
      'id': id,
      'code': code,
      'name': name,
      'displayName': displayName,
      'logoUrl': logoUrl,
      'iconUrl': iconUrl,
      'splashUrl': splashUrl,
      'primaryColorHex': primaryColorHex,
      'secondaryColorHex': secondaryColorHex,
      'accentColorHex': accentColorHex,
      'supportPhone': supportPhone,
      'supportEmail': supportEmail,
      'whatsappNumber': whatsappNumber,
      'currency': currency,
      'defaultLanguage': defaultLanguage,
      'features': features,
    };
  }
}
