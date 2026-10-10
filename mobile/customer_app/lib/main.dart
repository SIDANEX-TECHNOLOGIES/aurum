import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:core_domain/core_domain.dart';
import 'package:core_ui/core_ui.dart';

final tenantConfigProvider = StateProvider<TenantConfig>((ref) {
  return TenantConfig.demo();
});

void main() {
  runApp(const ProviderScope(child: AurumCustomerApp()));
}

class AurumCustomerApp extends ConsumerWidget {
  const AurumCustomerApp({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final config = ref.watch(tenantConfigProvider);
    final theme = TenantTheme(config: config);

    return MaterialApp(
      title: config.name,
      debugShowCheckedModeBanner: false,
      theme: theme.toThemeData(isDark: false),
      darkTheme: theme.toThemeData(isDark: true),
      themeMode: ThemeMode.system,
      home: const CustomerSplashScreen(),
    );
  }
}

class CustomerSplashScreen extends ConsumerWidget {
  const CustomerSplashScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final config = ref.watch(tenantConfigProvider);
    final theme = Theme.of(context);

    return Scaffold(
      body: SafeArea(
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 24.0, vertical: 32.0),
          child: Column(
            mainAxisAlignment: MainAxisAlignment.center,
            crossAxisAlignment: CrossAxisAlignment.center,
            children: [
              const Spacer(),
              // Animated Gold Monogram
              Container(
                width: 96,
                height: 96,
                decoration: BoxDecoration(
                  shape: BoxShape.circle,
                  gradient: LinearGradient(
                    colors: [
                      theme.colorScheme.primary,
                      theme.colorScheme.secondary,
                    ],
                    begin: Alignment.topLeft,
                    end: Alignment.bottomRight,
                  ),
                  boxShadow: [
                    BoxShadow(
                      color: theme.colorScheme.primary.withAlpha(80),
                      blurRadius: 24,
                      offset: const Offset(0, 8),
                    ),
                  ],
                ),
                child: Center(
                  child: Text(
                    config.name.isNotEmpty ? config.name.substring(0, 1) : 'A',
                    style: const TextStyle(
                      fontSize: 44,
                      fontWeight: FontWeight.bold,
                      color: Colors.black,
                    ),
                  ),
                ),
              ),
              const SizedBox(height: 28),
              // Tenant Store Name
              Text(
                config.name,
                textAlign: TextAlign.center,
                style: theme.textTheme.titleLarge?.copyWith(
                  fontSize: 24,
                  fontWeight: FontWeight.w700,
                  letterSpacing: -0.5,
                ),
              ),
              const SizedBox(height: 8),
              Text(
                'Gold Savings • Jewellery • Digi Gold',
                textAlign: TextAlign.center,
                style: theme.textTheme.bodyMedium?.copyWith(
                  color: theme.colorScheme.onSurface.withAlpha(160),
                ),
              ),
              const Spacer(),
              // Get Started Action (Accessible 48dp+ tap target)
              BrandButton(
                label: 'Get Started with Mobile OTP',
                icon: Icons.phone_android,
                onPressed: () {
                  ScaffoldMessenger.of(context).showSnackBar(
                    SnackBar(
                      content: Text('Customer OTP login for ${config.name} (Phase 1)'),
                      behavior: SnackBarBehavior.floating,
                    ),
                  );
                },
              ),
              const SizedBox(height: 12),
              Text(
                'Powered by AURUM White-Label Platform',
                style: theme.textTheme.bodyMedium?.copyWith(
                  fontSize: 12,
                  color: theme.colorScheme.onSurface.withAlpha(120),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
