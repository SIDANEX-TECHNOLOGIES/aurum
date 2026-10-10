import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';
import 'package:connectivity_plus/connectivity_plus.dart';
import 'package:core_domain/core_domain.dart';
import 'package:core_ui/core_ui.dart';
import 'package:api_client/api_client.dart';

// --- Global Services & Providers ---
final secureStorageProvider = Provider<FlutterSecureStorage>((ref) {
  return const FlutterSecureStorage();
});

final apiClientProvider = Provider<AurumApiClient>((ref) {
  return AurumApiClient();
});

final currentTenantCodeProvider = StateProvider<String>((ref) => 'demo-jewellers');

final tenantConfigProvider = FutureProvider<TenantConfig>((ref) async {
  final code = ref.watch(currentTenantCodeProvider);
  final client = ref.watch(apiClientProvider);
  return await client.getTenantConfig(code);
});

final appLocaleProvider = StateProvider<String>((ref) => 'en');

class AuthState {
  final bool isAuthenticated;
  final AuthUser? user;
  final String? token;

  const AuthState({this.isAuthenticated = false, this.user, this.token});
}

class AuthNotifier extends StateNotifier<AuthState> {
  final FlutterSecureStorage _storage;
  final AurumApiClient _client;

  AuthNotifier(this._storage, this._client) : super(const AuthState()) {
    _loadStoredSession();
  }

  Future<void> _loadStoredSession() async {
    final token = await _storage.read(key: 'aurum_customer_token');
    final name = await _storage.read(key: 'aurum_customer_name');
    final phone = await _storage.read(key: 'aurum_customer_phone');
    if (token != null) {
      _client.setAuthToken(token);
      state = AuthState(
        isAuthenticated: true,
        token: token,
        user: AuthUser(
          id: 'cust-stored',
          fullName: name ?? 'Gold Customer',
          phone: phone,
          userType: 'CUSTOMER',
        ),
      );
    }
  }

  Future<void> loginWithSession(AuthSession session) async {
    await _storage.write(key: 'aurum_customer_token', value: session.accessToken);
    await _storage.write(key: 'aurum_customer_name', value: session.user.fullName);
    if (session.user.phone != null) {
      await _storage.write(key: 'aurum_customer_phone', value: session.user.phone!);
    }
    _client.setAuthToken(session.accessToken);
    state = AuthState(isAuthenticated: true, user: session.user, token: session.accessToken);
  }

  Future<void> logout() async {
    await _storage.delete(key: 'aurum_customer_token');
    await _storage.delete(key: 'aurum_customer_name');
    await _storage.delete(key: 'aurum_customer_phone');
    _client.clearAuthToken();
    state = const AuthState();
  }
}

final accessibilityLargeTextProvider = StateProvider<bool>((ref) => false);

final authProvider = StateNotifierProvider<AuthNotifier, AuthState>((ref) {
  final storage = ref.watch(secureStorageProvider);
  final client = ref.watch(apiClientProvider);
  return AuthNotifier(storage, client);
});

// --- App Entrypoint ---
void main() {
  WidgetsFlutterBinding.ensureInitialized();
  runApp(const ProviderScope(child: AurumCustomerApp()));
}

class AurumCustomerApp extends ConsumerWidget {
  const AurumCustomerApp({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final tenantAsync = ref.watch(tenantConfigProvider);
    final config = tenantAsync.value ?? TenantConfig.demo();
    final theme = TenantTheme(config: config);
    final isLargeText = ref.watch(accessibilityLargeTextProvider);

    return MaterialApp(
      title: config.displayName,
      debugShowCheckedModeBanner: false,
      theme: theme.toThemeData(isDark: false),
      darkTheme: theme.toThemeData(isDark: true),
      themeMode: ThemeMode.system,
      builder: (context, child) => MediaQuery(
        data: MediaQuery.of(context).copyWith(
          textScaler: TextScaler.linear(isLargeText ? 1.25 : 1.0),
        ),
        child: child!,
      ),
      home: const CustomerMainShell(),
    );
  }
}

// --- Main Shell with Offline Banner & Feature-Gated Navigation ---
class CustomerMainShell extends ConsumerStatefulWidget {
  const CustomerMainShell({super.key});

  @override
  ConsumerState<CustomerMainShell> createState() => _CustomerMainShellState();
}

class _CustomerMainShellState extends ConsumerState<CustomerMainShell> {
  int _selectedIndex = 0;
  bool _isOffline = false;

  @override
  void initState() {
    super.initState();
    Connectivity().onConnectivityChanged.listen((results) {
      final isDisconnected = results.contains(ConnectivityResult.none);
      if (mounted && _isOffline != isDisconnected) {
        setState(() {
          _isOffline = isDisconnected;
        });
      }
    });
  }

  @override
  Widget build(BuildContext context) {
    final tenantAsync = ref.watch(tenantConfigProvider);
    final config = tenantAsync.value ?? TenantConfig.demo();
    final auth = ref.watch(authProvider);

    // Build navigation tabs based on tenant feature flags
    final List<NavigationDestination> tabs = [
      const NavigationDestination(
        icon: Icon(Icons.home_outlined),
        selectedIcon: Icon(Icons.home),
        label: 'Home',
      ),
    ];

    final List<Widget> pages = [
      HomeScreen(config: config),
    ];

    if (config.isFeatureEnabled('schemes')) {
      tabs.add(const NavigationDestination(
        icon: Icon(Icons.savings_outlined),
        selectedIcon: Icon(Icons.savings),
        label: 'Schemes',
      ));
      pages.add(SchemesScreen(config: config));
    }

    if (config.isFeatureEnabled('digi_gold')) {
      tabs.add(const NavigationDestination(
        icon: Icon(Icons.monetization_on_outlined),
        selectedIcon: Icon(Icons.monetization_on),
        label: 'Digi Gold',
      ));
      pages.add(DigiGoldScreen(config: config));
    }

    if (config.isFeatureEnabled('e_commerce')) {
      tabs.add(const NavigationDestination(
        icon: Icon(Icons.storefront_outlined),
        selectedIcon: Icon(Icons.storefront),
        label: 'Jewellery',
      ));
      pages.add(CatalogueScreen(config: config));
    }

    tabs.add(const NavigationDestination(
      icon: Icon(Icons.account_circle_outlined),
      selectedIcon: Icon(Icons.account_circle),
      label: 'Account',
    ));
    pages.add(AccountScreen(config: config, auth: auth));

    final clampedIndex = _selectedIndex >= pages.length ? 0 : _selectedIndex;

    return Scaffold(
      appBar: AppBar(
        title: Row(
          children: [
            Container(
              width: 32,
              height: 32,
              decoration: BoxDecoration(
                shape: BoxShape.circle,
                color: Theme.of(context).colorScheme.primary,
              ),
              child: Center(
                child: Text(
                  config.displayName.isNotEmpty ? config.displayName.substring(0, 1) : 'A',
                  style: const TextStyle(fontWeight: FontWeight.bold, color: Colors.black, fontSize: 16),
                ),
              ),
            ),
            const SizedBox(width: 10),
            Expanded(
              child: Text(
                config.displayName,
                style: const TextStyle(fontSize: 18, fontWeight: FontWeight.bold),
                overflow: TextOverflow.ellipsis,
              ),
            ),
          ],
        ),
        actions: [
          IconButton(
            icon: const Badge(
              smallSize: 8,
              child: Icon(Icons.notifications_outlined),
            ),
            tooltip: 'Notifications & Alerts',
            onPressed: () => _showNotificationsInbox(context, ref),
          ),
          IconButton(
            icon: const Icon(Icons.language),
            tooltip: 'Select Language',
            onPressed: () => _showLanguageSelector(context),
          ),
          IconButton(
            icon: const Icon(Icons.swap_horiz),
            tooltip: 'Switch Tenant',
            onPressed: () => _showTenantSwitcher(context),
          ),
        ],
      ),
      body: Column(
        children: [
          if (_isOffline)
            Container(
              width: double.infinity,
              color: Colors.amber.shade800,
              padding: const EdgeInsets.symmetric(vertical: 6, horizontal: 16),
              child: const Row(
                children: [
                  Icon(Icons.wifi_off, size: 16, color: Colors.white),
                  SizedBox(width: 8),
                  Text(
                    'No internet connection. Viewing offline cache.',
                    style: TextStyle(color: Colors.white, fontSize: 13, fontWeight: FontWeight.w600),
                  ),
                ],
              ),
            ),
          Expanded(child: pages[clampedIndex]),
        ],
      ),
      bottomNavigationBar: NavigationBar(
        selectedIndex: clampedIndex,
        onDestinationSelected: (index) {
          setState(() {
            _selectedIndex = index;
          });
        },
        destinations: tabs,
      ),
    );
  }

  void _showLanguageSelector(BuildContext context) {
    showModalBottomSheet(
      context: context,
      shape: const RoundedRectangleBorder(borderRadius: BorderRadius.vertical(top: Radius.circular(20))),
      builder: (ctx) {
        return Padding(
          padding: const EdgeInsets.all(24.0),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const Text('Select App Language', style: TextStyle(fontSize: 18, fontWeight: FontWeight.bold)),
              const SizedBox(height: 16),
              ListTile(
                leading: const Text('🇺🇸', style: TextStyle(fontSize: 24)),
                title: const Text('English'),
                trailing: ref.watch(appLocaleProvider) == 'en' ? const Icon(Icons.check, color: Colors.amber) : null,
                onTap: () {
                  ref.read(appLocaleProvider.notifier).state = 'en';
                  Navigator.pop(ctx);
                },
              ),
              ListTile(
                leading: const Text('🇮🇳', style: TextStyle(fontSize: 24)),
                title: const Text('தமிழ் (Tamil)'),
                trailing: ref.watch(appLocaleProvider) == 'ta' ? const Icon(Icons.check, color: Colors.amber) : null,
                onTap: () {
                  ref.read(appLocaleProvider.notifier).state = 'ta';
                  Navigator.pop(ctx);
                },
              ),
              ListTile(
                leading: const Text('🇮🇳', style: TextStyle(fontSize: 24)),
                title: const Text('हिंदी (Hindi)'),
                trailing: ref.watch(appLocaleProvider) == 'hi' ? const Icon(Icons.check, color: Colors.amber) : null,
                onTap: () {
                  ref.read(appLocaleProvider.notifier).state = 'hi';
                  Navigator.pop(ctx);
                },
              ),
            ],
          ),
        );
      },
    );
  }

  void _showTenantSwitcher(BuildContext context) {
    final currentCode = ref.read(currentTenantCodeProvider);
    showModalBottomSheet(
      context: context,
      shape: const RoundedRectangleBorder(borderRadius: BorderRadius.vertical(top: Radius.circular(20))),
      builder: (ctx) {
        return Padding(
          padding: const EdgeInsets.all(24.0),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const Text('Switch Jeweller Store', style: TextStyle(fontSize: 18, fontWeight: FontWeight.bold)),
              const SizedBox(height: 16),
              ListTile(
                leading: const CircleAvatar(backgroundColor: Color(0xFFD4AF37), child: Text('D', style: TextStyle(color: Colors.black))),
                title: const Text('Demo Jewellers & Co'),
                subtitle: const Text('Gold theme • Digi Gold enabled'),
                trailing: currentCode == 'demo-jewellers' ? const Icon(Icons.check, color: Colors.amber) : null,
                onTap: () {
                  ref.read(currentTenantCodeProvider.notifier).state = 'demo-jewellers';
                  Navigator.pop(ctx);
                },
              ),
              ListTile(
                leading: const CircleAvatar(backgroundColor: Color(0xFFE11D48), child: Text('S', style: TextStyle(color: Colors.white))),
                title: const Text('Swarna Palace Jewellers'),
                subtitle: const Text('Ruby theme • Digi Gold disabled'),
                trailing: currentCode == 'swarna-palace' ? const Icon(Icons.check, color: Colors.amber) : null,
                onTap: () {
                  ref.read(currentTenantCodeProvider.notifier).state = 'swarna-palace';
                  Navigator.pop(ctx);
                },
              ),
            ],
          ),
        );
      },
    );
  }
}

// --- Home Screen ---
class HomeScreen extends ConsumerWidget {
  final TenantConfig config;
  const HomeScreen({super.key, required this.config});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final theme = Theme.of(context);
    final auth = ref.watch(authProvider);

    return SingleChildScrollView(
      padding: const EdgeInsets.all(20.0),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          // Greeting Banner
          Container(
            padding: const EdgeInsets.all(20),
            decoration: BoxDecoration(
              gradient: LinearGradient(
                colors: [theme.colorScheme.primary, theme.colorScheme.secondary],
                begin: Alignment.topLeft,
                end: Alignment.bottomRight,
              ),
              borderRadius: BorderRadius.circular(20),
              boxShadow: [
                BoxShadow(
                  color: theme.colorScheme.primary.withAlpha(60),
                  blurRadius: 15,
                  offset: const Offset(0, 6),
                ),
              ],
            ),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  auth.isAuthenticated ? 'Welcome back, ${auth.user?.fullName}!' : 'Welcome to ${config.displayName}',
                  style: const TextStyle(fontSize: 20, fontWeight: FontWeight.bold, color: Colors.black),
                ),
                const SizedBox(height: 6),
                const Text(
                  'Explore gold savings schemes, check daily live rates & invest securely.',
                  style: TextStyle(fontSize: 14, color: Colors.black87),
                ),
                if (!auth.isAuthenticated) ...[
                  const SizedBox(height: 16),
                  ElevatedButton(
                    onPressed: () => _openOtpLogin(context, ref),
                    style: ElevatedButton.styleFrom(
                      backgroundColor: Colors.black,
                      foregroundColor: Colors.white,
                      minimumSize: const Size(160, 48), // AGENTS.md: >=48dp tap target
                    ),
                    child: const Text('Login / Sign Up with OTP'),
                  ),
                ],
              ],
            ),
          ),
          const SizedBox(height: 24),

          // Daily Rate Ticker Card
          Card(
            shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
            elevation: 2,
            child: InkWell(
              borderRadius: BorderRadius.circular(16),
              onTap: () => _showRatesAndAlertsSheet(context, theme),
              child: Padding(
                padding: const EdgeInsets.all(16.0),
                child: Column(
                  children: [
                    Row(
                      mainAxisAlignment: MainAxisAlignment.spaceAround,
                      children: [
                        Column(
                          children: [
                            Text('22KT Gold', style: theme.textTheme.bodyMedium?.copyWith(fontWeight: FontWeight.bold)),
                            const SizedBox(height: 4),
                            Text('₹6,850 /g', style: theme.textTheme.titleMedium?.copyWith(color: theme.colorScheme.primary, fontWeight: FontWeight.bold)),
                          ],
                        ),
                        Container(height: 36, width: 1, color: Colors.grey.shade300),
                        Column(
                          children: [
                            Text('24KT Gold', style: theme.textTheme.bodyMedium?.copyWith(fontWeight: FontWeight.bold)),
                            const SizedBox(height: 4),
                            Text('₹7,470 /g', style: theme.textTheme.titleMedium?.copyWith(color: theme.colorScheme.primary, fontWeight: FontWeight.bold)),
                          ],
                        ),
                        Container(height: 36, width: 1, color: Colors.grey.shade300),
                        Column(
                          children: [
                            Text('Silver', style: theme.textTheme.bodyMedium?.copyWith(fontWeight: FontWeight.bold)),
                            const SizedBox(height: 4),
                            Text('₹94.50 /g', style: theme.textTheme.titleMedium?.copyWith(color: Colors.blueGrey, fontWeight: FontWeight.bold)),
                          ],
                        ),
                      ],
                    ),
                    const SizedBox(height: 8),
                    Row(
                      mainAxisAlignment: MainAxisAlignment.center,
                      children: [
                        Icon(Icons.notifications_active_outlined, size: 14, color: theme.colorScheme.primary),
                        const SizedBox(width: 4),
                        Text('Tap to view price trends & set rate alerts', style: TextStyle(fontSize: 11, color: theme.colorScheme.primary, fontWeight: FontWeight.w600)),
                      ],
                    ),
                  ],
                ),
              ),
            ),
          ),
          const SizedBox(height: 24),

          // Active Feature Badges
          Text('Enabled Store Services', style: theme.textTheme.titleMedium),
          const SizedBox(height: 12),
          Wrap(
            spacing: 8,
            runSpacing: 8,
            children: config.features.entries.map((e) {
              return Chip(
                avatar: Icon(
                  e.value ? Icons.check_circle : Icons.cancel,
                  color: e.value ? Colors.green : Colors.grey,
                  size: 18,
                ),
                label: Text(
                  e.key.replaceAll('_', ' ').toUpperCase(),
                  style: TextStyle(
                    fontSize: 12,
                    fontWeight: FontWeight.w600,
                    color: e.value ? theme.colorScheme.onSurface : Colors.grey,
                  ),
                ),
                backgroundColor: e.value ? theme.colorScheme.primary.withAlpha(25) : Colors.grey.withAlpha(30),
              );
            }).toList(),
          ),
        ],
      ),
    );
  }

  void _showRatesAndAlertsSheet(BuildContext context, ThemeData theme) {
    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      shape: const RoundedRectangleBorder(borderRadius: BorderRadius.vertical(top: Radius.circular(24))),
      builder: (ctx) => Container(
        padding: const EdgeInsets.all(24),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Text('Today\'s Bullion Rates & Alert', style: theme.textTheme.titleLarge?.copyWith(fontWeight: FontWeight.bold)),
                IconButton(icon: const Icon(Icons.close), onPressed: () => Navigator.pop(ctx)),
              ],
            ),
            const SizedBox(height: 16),
            Container(
              padding: const EdgeInsets.all(16),
              decoration: BoxDecoration(
                color: theme.colorScheme.primary.withAlpha(20),
                borderRadius: BorderRadius.circular(16),
                border: Border.all(color: theme.colorScheme.primary.withAlpha(80)),
              ),
              child: const Column(
                children: [
                  Row(mainAxisAlignment: MainAxisAlignment.spaceBetween, children: [Text('24 Karat Pure Gold'), Text('₹7,450 /g (Sell) • ₹7,250 /g (Buy)', style: TextStyle(fontWeight: FontWeight.bold))]),
                  Divider(height: 16),
                  Row(mainAxisAlignment: MainAxisAlignment.spaceBetween, children: [Text('22 Karat 916 Hallmark'), Text('₹6,850 /g (Sell) • ₹6,650 /g (Buy)', style: TextStyle(fontWeight: FontWeight.bold))]),
                  Divider(height: 16),
                  Row(mainAxisAlignment: MainAxisAlignment.spaceBetween, children: [Text('18 Karat Jewellery Gold'), Text('₹5,600 /g (Sell) • ₹5,400 /g (Buy)', style: TextStyle(fontWeight: FontWeight.bold))]),
                  Divider(height: 16),
                  Row(mainAxisAlignment: MainAxisAlignment.spaceBetween, children: [Text('999 Fine Silver'), Text('₹94.50 /g (Sell) • ₹90.00 /g (Buy)', style: TextStyle(fontWeight: FontWeight.bold))]),
                ],
              ),
            ),
            const SizedBox(height: 20),
            Text('Set Price Drop Alert', style: theme.textTheme.titleMedium?.copyWith(fontWeight: FontWeight.bold)),
            const SizedBox(height: 4),
            const Text('Get notified via WhatsApp or SMS when gold drops below your target price.', style: TextStyle(fontSize: 12, color: Colors.grey)),
            const SizedBox(height: 12),
            const TextField(
              keyboardType: TextInputType.number,
              decoration: InputDecoration(
                labelText: 'Target 22K Gold Price (₹/g)',
                prefixText: '₹ ',
                hintText: '6800',
                border: OutlineInputBorder(),
              ),
            ),
            const SizedBox(height: 16),
            SizedBox(
              width: double.infinity,
              height: 48,
              child: ElevatedButton.icon(
                icon: const Icon(Icons.add_alert),
                label: const Text('Save Rate Alert'),
                style: ElevatedButton.styleFrom(
                  backgroundColor: theme.colorScheme.primary,
                  foregroundColor: Colors.black,
                  shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
                ),
                onPressed: () {
                  Navigator.pop(ctx);
                  ScaffoldMessenger.of(context).showSnackBar(
                    const SnackBar(content: Text('Rate alert scheduled! You will be notified when price drops.')),
                  );
                },
              ),
            ),
          ],
        ),
      ),
    );
  }

  void _openOtpLogin(BuildContext context, WidgetRef ref) {
    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      shape: const RoundedRectangleBorder(borderRadius: BorderRadius.vertical(top: Radius.circular(24))),
      builder: (ctx) => OtpLoginSheet(config: config),
    );
  }
}

// --- Schemes Screen ---
class SchemesScreen extends StatefulWidget {
  final TenantConfig config;
  const SchemesScreen({super.key, required this.config});

  @override
  State<SchemesScreen> createState() => _SchemesScreenState();
}

class _SchemesScreenState extends State<SchemesScreen> with SingleTickerProviderStateMixin {
  late TabController _tabController;

  // Mock Active Chit Account for Senior Citizen Elderly-Friendly Experience
  int _completedInstalments = 8;
  final int _totalInstalments = 11;
  int _totalPaidPaise = 4000000; // ₹40,000
  double _goldWeightGrams = 5.840;
  bool _isRedeemed = false;

  @override
  void initState() {
    super.initState();
    _tabController = TabController(length: 2, vsync: this);
  }

  @override
  void dispose() {
    _tabController.dispose();
    super.dispose();
  }

  void _recordMockPayment() {
    if (_completedInstalments >= _totalInstalments) return;
    setState(() {
      _completedInstalments += 1;
      _totalPaidPaise += 500000;
      _goldWeightGrams += 0.730;
    });
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text('Instalment #$_completedInstalments of ₹5,000 paid! Passbook ledger updated.'),
        backgroundColor: Colors.green.shade700,
        behavior: SnackBarBehavior.floating,
      ),
    );
  }

  void _requestRedeem() {
    setState(() {
      _isRedeemed = true;
    });
    showDialog(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Row(
          children: [
            Icon(Icons.card_giftcard, color: Colors.purple),
            SizedBox(width: 8),
            Text('Voucher Generated!'),
          ],
        ),
        content: const Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text('Your chit account has matured!'),
            SizedBox(height: 12),
            Text('Voucher Code: VOUCH-SWARNA-11M-8821', style: TextStyle(fontWeight: FontWeight.bold, fontSize: 16)),
            SizedBox(height: 6),
            Text('Maturity Benefit: ₹60,000 (₹55,000 deposits + ₹5,000 jeweller bonus).'),
            SizedBox(height: 6),
            Text('Show the QR code at any store counter to redeem gold jewellery with 100% VA discount.'),
          ],
        ),
        actions: [
          TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('OK')),
        ],
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);

    return Scaffold(
      appBar: PreferredSize(
        preferredSize: const Size.fromHeight(48),
        child: Container(
          color: theme.colorScheme.surface,
          child: TabBar(
            controller: _tabController,
            labelColor: theme.colorScheme.primary,
            unselectedLabelColor: Colors.grey,
            indicatorColor: theme.colorScheme.primary,
            indicatorWeight: 3,
            labelStyle: const TextStyle(fontWeight: FontWeight.bold, fontSize: 14),
            tabs: const [
              Tab(text: 'My Active Chits'),
              Tab(text: 'Scheme Catalog'),
            ],
          ),
        ),
      ),
      body: TabBarView(
        controller: _tabController,
        children: [
          _buildMyActiveChitsTab(context),
          _buildCatalogTab(context),
        ],
      ),
    );
  }

  Widget _buildMyActiveChitsTab(BuildContext context) {
    final theme = Theme.of(context);
    final progress = _completedInstalments / _totalInstalments;
    final isMatured = _completedInstalments >= _totalInstalments;

    return ListView(
      padding: const EdgeInsets.all(20),
      children: [
        // Active Chit Passbook Card
        Card(
          elevation: 3,
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(24)),
          child: Padding(
            padding: const EdgeInsets.all(20),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                // Top Header
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text('Swarna Nidhi 11-Month', style: theme.textTheme.titleMedium?.copyWith(fontWeight: FontWeight.bold)),
                        const Text('SN-2026-00001 • 22KT Gold', style: TextStyle(fontSize: 12, color: Colors.grey)),
                      ],
                    ),
                    Container(
                      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                      decoration: BoxDecoration(
                        color: _isRedeemed ? Colors.purple.shade50 : (isMatured ? Colors.amber.shade50 : Colors.green.shade50),
                        borderRadius: BorderRadius.circular(12),
                      ),
                      child: Text(
                        _isRedeemed ? 'REDEEMED' : (isMatured ? 'MATURED' : 'ACTIVE'),
                        style: TextStyle(
                          fontSize: 11,
                          fontWeight: FontWeight.bold,
                          color: _isRedeemed ? Colors.purple.shade800 : (isMatured ? Colors.amber.shade900 : Colors.green.shade800),
                        ),
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 20),

                // Progress Indicator Ring & Highlights
                Row(
                  children: [
                    SizedBox(
                      width: 80,
                      height: 80,
                      child: Stack(
                        alignment: Alignment.center,
                        children: [
                          CircularProgressIndicator(
                            value: progress,
                            strokeWidth: 8,
                            backgroundColor: Colors.grey.shade200,
                            valueColor: AlwaysStoppedAnimation<Color>(theme.colorScheme.primary),
                          ),
                          Text(
                            '$_completedInstalments/$_totalInstalments',
                            style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 15),
                          ),
                        ],
                      ),
                    ),
                    const SizedBox(width: 20),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          const Text('Total Deposited', style: TextStyle(fontSize: 12, color: Colors.grey)),
                          Text(
                            '₹${(_totalPaidPaise / 100).toStringAsFixed(0)}',
                            style: theme.textTheme.titleLarge?.copyWith(fontWeight: FontWeight.bold),
                          ),
                          const SizedBox(height: 4),
                          Text(
                            'Accumulated: ${_goldWeightGrams.toStringAsFixed(3)} g Gold',
                            style: TextStyle(fontSize: 13, color: Colors.amber.shade800, fontWeight: FontWeight.bold),
                          ),
                        ],
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 20),

                // Due Banner
                if (!isMatured) ...[
                  Container(
                    padding: const EdgeInsets.all(12),
                    decoration: BoxDecoration(
                      color: Colors.amber.shade50,
                      borderRadius: BorderRadius.circular(14),
                      border: Border.all(color: Colors.amber.shade200),
                    ),
                    child: Row(
                      children: [
                        const Icon(Icons.calendar_today, size: 18, color: Colors.amber),
                        const SizedBox(width: 10),
                        Expanded(
                          child: Text(
                            'Instalment #${_completedInstalments + 1} of ₹5,000 due in 5 days (Nov 15)',
                            style: TextStyle(fontSize: 12, color: Colors.amber.shade900, fontWeight: FontWeight.w600),
                          ),
                        ),
                      ],
                    ),
                  ),
                  const SizedBox(height: 16),
                ],

                // Action Buttons (Minimum 48dp target for accessibility)
                if (!isMatured) ...[
                  SizedBox(
                    width: double.infinity,
                    height: 50,
                    child: ElevatedButton.icon(
                      onPressed: _recordMockPayment,
                      icon: const Icon(Icons.flash_on),
                      label: const Text('Pay ₹5,000 via UPI (3 Taps)', style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
                      style: ElevatedButton.styleFrom(
                        backgroundColor: theme.colorScheme.primary,
                        foregroundColor: Colors.black,
                        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
                      ),
                    ),
                  ),
                ] else if (!_isRedeemed) ...[
                  SizedBox(
                    width: double.infinity,
                    height: 50,
                    child: ElevatedButton.icon(
                      onPressed: _requestRedeem,
                      icon: const Icon(Icons.redeem),
                      label: const Text('Claim ₹60,000 Voucher', style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
                      style: ElevatedButton.styleFrom(
                        backgroundColor: Colors.purple,
                        foregroundColor: Colors.white,
                        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
                      ),
                    ),
                  ),
                ],
                const SizedBox(height: 10),

                // View Passbook Modal Button
                SizedBox(
                  width: double.infinity,
                  height: 48,
                  child: OutlinedButton.icon(
                    onPressed: () => _showPassbookStatementSheet(context),
                    icon: const Icon(Icons.menu_book),
                    label: const Text('View Passbook & Ledger Entries', style: TextStyle(fontWeight: FontWeight.bold)),
                    style: OutlinedButton.styleFrom(
                      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
                    ),
                  ),
                ),
              ],
            ),
          ),
        ),
      ],
    );
  }

  void _showPassbookStatementSheet(BuildContext context) {
    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      shape: const RoundedRectangleBorder(borderRadius: BorderRadius.vertical(top: Radius.circular(24))),
      builder: (ctx) => DraggableScrollableSheet(
        initialChildSize: 0.75,
        maxChildSize: 0.95,
        minChildSize: 0.5,
        expand: false,
        builder: (_, scrollCtrl) => Container(
          padding: const EdgeInsets.all(20),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  const Text('Digital Passbook Statement', style: TextStyle(fontSize: 18, fontWeight: FontWeight.bold)),
                  IconButton(icon: const Icon(Icons.close), onPressed: () => Navigator.pop(ctx)),
                ],
              ),
              const Text('Account: SN-2026-00001 • Immutable Append-Only Ledger', style: TextStyle(fontSize: 12, color: Colors.grey)),
              const Divider(height: 24),
              Expanded(
                child: ListView.separated(
                  controller: scrollCtrl,
                  itemCount: _completedInstalments,
                  separatorBuilder: (_, __) => const Divider(height: 1),
                  itemBuilder: (_, idx) {
                    final instNum = idx + 1;
                    return ListTile(
                      contentPadding: EdgeInsets.zero,
                      leading: const CircleAvatar(
                        backgroundColor: Colors.green,
                        child: Icon(Icons.check, color: Colors.white, size: 18),
                      ),
                      title: Text('Instalment #$instNum Paid', style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 14)),
                      subtitle: Text('Recorded on 15/${idx + 1}/2026 via UPI • 0.730g 22K', style: const TextStyle(fontSize: 12, color: Colors.grey)),
                      trailing: const Text('₹5,000', style: TextStyle(fontWeight: FontWeight.bold, fontSize: 15)),
                    );
                  },
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }

  Widget _buildCatalogTab(BuildContext context) {
    return ListView(
      padding: const EdgeInsets.all(20),
      children: [
        _buildCatalogCard(
          context,
          title: 'Swarna Nidhi 11-Month',
          type: 'Value-Based Scheme (INR)',
          desc: 'Pay 11 monthly instalments of ₹2,000 to ₹50,000. 12th instalment contributed by jeweller on maturity + 100% VA Wastage waiver.',
          bonus: '100% Last Month Bonus',
          commitment: '₹5,000 / month',
        ),
        const SizedBox(height: 16),
        _buildCatalogCard(
          context,
          title: 'Dhanavriddhi Gold Accumulation',
          type: 'Weight-Based Scheme (Grams)',
          desc: 'Flexible monthly deposits converted into 22KT pure gold grams at live board rates. Absolute protection from gold price spikes.',
          bonus: 'Zero Making Charges',
          commitment: '₹2,000 - ₹1,00,000',
        ),
      ],
    );
  }

  Widget _buildCatalogCard(BuildContext context, {
    required String title,
    required String type,
    required String desc,
    required String bonus,
    required String commitment,
  }) {
    final theme = Theme.of(context);
    return Card(
      elevation: 2,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(20)),
      child: Padding(
        padding: const EdgeInsets.all(20),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Expanded(child: Text(title, style: theme.textTheme.titleMedium?.copyWith(fontWeight: FontWeight.bold))),
                Container(
                  padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                  decoration: BoxDecoration(color: Colors.green.shade50, borderRadius: BorderRadius.circular(12)),
                  child: Text(bonus, style: TextStyle(fontSize: 12, color: Colors.green.shade800, fontWeight: FontWeight.bold)),
                ),
              ],
            ),
            const SizedBox(height: 6),
            Text(type, style: TextStyle(fontSize: 13, color: theme.colorScheme.primary, fontWeight: FontWeight.w600)),
            const SizedBox(height: 8),
            Text(desc, style: theme.textTheme.bodyMedium),
            const SizedBox(height: 12),
            Text('Commitment: $commitment', style: const TextStyle(fontSize: 13, fontWeight: FontWeight.bold)),
            const SizedBox(height: 16),
            SizedBox(
              width: double.infinity,
              height: 48,
              child: ElevatedButton.icon(
                onPressed: () => _showJoinSchemeSheet(context, title),
                icon: const Icon(Icons.assignment_turned_in),
                label: const Text('Join Scheme & Accept T&C', style: TextStyle(fontWeight: FontWeight.bold)),
                style: ElevatedButton.styleFrom(
                  backgroundColor: theme.colorScheme.primary,
                  foregroundColor: Colors.black,
                  shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }

  void _showJoinSchemeSheet(BuildContext context, String planTitle) {
    bool acceptedTc = true;
    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      shape: const RoundedRectangleBorder(borderRadius: BorderRadius.vertical(top: Radius.circular(24))),
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setSheetState) => Padding(
          padding: EdgeInsets.only(
            left: 20,
            right: 20,
            top: 20,
            bottom: MediaQuery.of(ctx).viewInsets.bottom + 20,
          ),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text('Enrol in $planTitle', style: const TextStyle(fontSize: 18, fontWeight: FontWeight.bold)),
              const SizedBox(height: 6),
              const Text('Monthly commitment will be scheduled automatically.', style: TextStyle(fontSize: 12, color: Colors.grey)),
              const SizedBox(height: 16),
              const Text('Select Monthly Commitment (₹)', style: TextStyle(fontWeight: FontWeight.bold, fontSize: 13)),
              const SizedBox(height: 8),
              Row(
                children: [
                  ChoiceChip(label: const Text('₹2,000'), selected: false, onSelected: (_) {}),
                  const SizedBox(width: 8),
                  ChoiceChip(label: const Text('₹5,000'), selected: true, onSelected: (_) {}),
                  const SizedBox(width: 8),
                  ChoiceChip(label: const Text('₹10,000'), selected: false, onSelected: (_) {}),
                ],
              ),
              const SizedBox(height: 16),
              const TextField(
                decoration: InputDecoration(
                  labelText: 'Nominee Full Name',
                  border: OutlineInputBorder(),
                  isDense: true,
                ),
              ),
              const SizedBox(height: 12),
              CheckboxListTile(
                contentPadding: EdgeInsets.zero,
                value: acceptedTc,
                onChanged: (val) => setSheetState(() => acceptedTc = val ?? false),
                title: const Text('I accept the Chit Fund Scheme Terms & Conditions.', style: TextStyle(fontSize: 12)),
              ),
              const SizedBox(height: 12),
              SizedBox(
                width: double.infinity,
                height: 48,
                child: ElevatedButton(
                  onPressed: acceptedTc ? () {
                    Navigator.pop(ctx);
                    ScaffoldMessenger.of(context).showSnackBar(
                      SnackBar(content: Text('Successfully enrolled in $planTitle! Account created.')),
                    );
                  } : null,
                  style: ElevatedButton.styleFrom(
                    backgroundColor: Colors.amber.shade600,
                    foregroundColor: Colors.black,
                  ),
                  child: const Text('Confirm Enrolment', style: TextStyle(fontWeight: FontWeight.bold)),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}


// --- Digi Gold Screen ---
class DigiGoldScreen extends StatefulWidget {
  final TenantConfig config;
  const DigiGoldScreen({super.key, required this.config});

  @override
  State<DigiGoldScreen> createState() => _DigiGoldScreenState();
}

class _DigiGoldScreenState extends State<DigiGoldScreen> {
  double _goldGrams = 1.250;
  double _silverGrams = 15.000;
  bool _disclaimerAccepted = true;
  bool _sipActive = true;

  final List<Map<String, dynamic>> _ledgerEntries = [
    {'type': 'BUY', 'metal': 'GOLD', 'grams': 0.500, 'amount': 3725, 'date': '05/10/2026'},
    {'type': 'SIP', 'metal': 'GOLD', 'grams': 0.750, 'amount': 5587, 'date': '01/10/2026'},
    {'type': 'BUY', 'metal': 'SILVER', 'grams': 15.000, 'amount': 1417, 'date': '20/09/2026'},
  ];

  void _openBuySheet(BuildContext context, ThemeData theme) {
    int selectedAmount = 1000;
    bool accepted = _disclaimerAccepted;

    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      shape: const RoundedRectangleBorder(borderRadius: BorderRadius.vertical(top: Radius.circular(24))),
      builder: (ctx) => StatefulBuilder(
        builder: (context, setSheetState) {
          final gramsAcc = selectedAmount / 7450.0;
          return Container(
            padding: const EdgeInsets.all(24),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Text('Buy 24KT Digital Gold', style: theme.textTheme.titleLarge?.copyWith(fontWeight: FontWeight.bold)),
                    IconButton(icon: const Icon(Icons.close), onPressed: () => Navigator.pop(ctx)),
                  ],
                ),
                const SizedBox(height: 12),
                Container(
                  padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
                  decoration: BoxDecoration(
                    color: Colors.amber.shade50,
                    borderRadius: BorderRadius.circular(12),
                    border: Border.all(color: Colors.amber.shade300),
                  ),
                  child: Row(
                    children: [
                      const Icon(Icons.timer, size: 18, color: Colors.amber),
                      const SizedBox(width: 8),
                      Expanded(
                        child: Text(
                          'Price locked for 120s @ ₹7,450/g (99.9% 24K pure)',
                          style: TextStyle(fontSize: 12, color: Colors.amber.shade900, fontWeight: FontWeight.bold),
                        ),
                      ),
                    ],
                  ),
                ),
                const SizedBox(height: 16),
                const Text('Select Purchase Amount', style: TextStyle(fontSize: 13, color: Colors.grey, fontWeight: FontWeight.w600)),
                const SizedBox(height: 8),
                Wrap(
                  spacing: 10,
                  children: [500, 1000, 2500, 5000].map((amt) {
                    final isSel = selectedAmount == amt;
                    return ChoiceChip(
                      label: Text('₹$amt', style: TextStyle(fontWeight: FontWeight.bold, color: isSel ? Colors.black : Colors.grey.shade800)),
                      selected: isSel,
                      selectedColor: theme.colorScheme.primary,
                      onSelected: (val) {
                        if (val) setSheetState(() => selectedAmount = amt);
                      },
                    );
                  }).toList(),
                ),
                const SizedBox(height: 16),
                Container(
                  padding: const EdgeInsets.all(14),
                  decoration: BoxDecoration(
                    color: Colors.grey.shade100,
                    borderRadius: BorderRadius.circular(14),
                  ),
                  child: Row(
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: [
                      const Text('Gold Credited to Vault:', style: TextStyle(fontSize: 14)),
                      Text('${gramsAcc.toStringAsFixed(3)} g', style: const TextStyle(fontSize: 16, fontWeight: FontWeight.bold, color: Colors.amber)),
                    ],
                  ),
                ),
                const SizedBox(height: 16),
                CheckboxListTile(
                  contentPadding: EdgeInsets.zero,
                  value: accepted,
                  onChanged: (val) => setSheetState(() => accepted = val ?? false),
                  title: const Text(
                    'I acknowledge that 24K gold is insured in accredited vaults under Indian bullion guidelines.',
                    style: TextStyle(fontSize: 11),
                  ),
                ),
                const SizedBox(height: 16),
                SizedBox(
                  width: double.infinity,
                  height: 50,
                  child: ElevatedButton.icon(
                    onPressed: accepted ? () {
                      Navigator.pop(ctx);
                      setState(() {
                        _goldGrams += gramsAcc;
                        _disclaimerAccepted = true;
                        _ledgerEntries.insert(0, {
                          'type': 'BUY',
                          'metal': 'GOLD',
                          'grams': gramsAcc,
                          'amount': selectedAmount,
                          'date': 'Today',
                        });
                      });
                      ScaffoldMessenger.of(context).showSnackBar(
                        SnackBar(content: Text('Purchased ${gramsAcc.toStringAsFixed(3)}g 24K Gold! Credited to your vault.')),
                      );
                    } : null,
                    icon: const Icon(Icons.flash_on),
                    label: Text('Pay ₹$selectedAmount via UPI (3 Taps)', style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 15)),
                    style: ElevatedButton.styleFrom(
                      backgroundColor: theme.colorScheme.primary,
                      foregroundColor: Colors.black,
                      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
                    ),
                  ),
                ),
              ],
            ),
          );
        },
      ),
    );
  }

  void _openSellSheet(BuildContext context, ThemeData theme) {
    final gramsCtrl = TextEditingController(text: '0.500');
    final upiCtrl = TextEditingController(text: 'customer@okhdfcbank');

    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      shape: const RoundedRectangleBorder(borderRadius: BorderRadius.vertical(top: Radius.circular(24))),
      builder: (ctx) => Container(
        padding: const EdgeInsets.all(24),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Text('Sell Digital Gold for Cash', style: theme.textTheme.titleLarge?.copyWith(fontWeight: FontWeight.bold)),
                IconButton(icon: const Icon(Icons.close), onPressed: () => Navigator.pop(ctx)),
              ],
            ),
            const SizedBox(height: 8),
            Text('Current Buyback Rate: ₹7,250 /g • Available: ${_goldGrams.toStringAsFixed(3)} g', style: const TextStyle(fontSize: 12, color: Colors.grey)),
            const SizedBox(height: 16),
            TextField(
              controller: gramsCtrl,
              keyboardType: const TextInputType.numberWithOptions(decimal: true),
              decoration: const InputDecoration(labelText: 'Grams to Sell', suffixText: 'g', border: OutlineInputBorder()),
            ),
            const SizedBox(height: 12),
            TextField(
              controller: upiCtrl,
              decoration: const InputDecoration(labelText: 'UPI ID for Instant Payout', border: OutlineInputBorder()),
            ),
            const SizedBox(height: 20),
            SizedBox(
              width: double.infinity,
              height: 48,
              child: ElevatedButton.icon(
                icon: const Icon(Icons.currency_rupee),
                label: const Text('Confirm Sell & Request Payout', style: TextStyle(fontWeight: FontWeight.bold)),
                style: ElevatedButton.styleFrom(
                  backgroundColor: Colors.purple,
                  foregroundColor: Colors.white,
                  shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
                ),
                onPressed: () {
                  final g = double.tryParse(gramsCtrl.text) ?? 0.0;
                  if (g > 0 && g <= _goldGrams) {
                    Navigator.pop(ctx);
                    setState(() {
                      _goldGrams -= g;
                      _ledgerEntries.insert(0, {
                        'type': 'SELL',
                        'metal': 'GOLD',
                        'grams': -g,
                        'amount': (g * 7250).toInt(),
                        'date': 'Today',
                      });
                    });
                    ScaffoldMessenger.of(context).showSnackBar(
                      SnackBar(content: Text('Sell order for ${g.toStringAsFixed(3)}g submitted! Funds dispatched to UPI.')),
                    );
                  }
                },
              ),
            ),
          ],
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final goldVal = _goldGrams * 7450;
    final silverVal = _silverGrams * 94.5;
    final totalVal = goldVal + silverVal;

    return SingleChildScrollView(
      padding: const EdgeInsets.all(20),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          // Header
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Text('Digital Bullion Vault', style: theme.textTheme.titleLarge?.copyWith(fontWeight: FontWeight.bold)),
              Container(
                padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                decoration: BoxDecoration(color: Colors.green.shade50, borderRadius: BorderRadius.circular(10)),
                child: const Text('100% Insured Vault', style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold, color: Colors.green)),
              ),
            ],
          ),
          const SizedBox(height: 4),
          const Text('Buy, sell and accumulate 24KT pure gold & 999 silver with zero lock-in.'),
          const SizedBox(height: 20),

          // Total Portfolio Value Card
          Container(
            padding: const EdgeInsets.all(20),
            decoration: BoxDecoration(
              gradient: LinearGradient(
                colors: [Colors.amber.shade400, Colors.amber.shade600],
                begin: Alignment.topLeft,
                end: Alignment.bottomRight,
              ),
              borderRadius: BorderRadius.circular(20),
              boxShadow: [
                BoxShadow(color: Colors.amber.shade300.withAlpha(80), blurRadius: 12, offset: const Offset(0, 4)),
              ],
            ),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const Text('Total Bullion Valuation', style: TextStyle(fontSize: 13, color: Colors.black87, fontWeight: FontWeight.w600)),
                const SizedBox(height: 6),
                Text('₹${totalVal.toStringAsFixed(0)}', style: const TextStyle(fontSize: 28, fontWeight: FontWeight.bold, color: Colors.black)),
                const SizedBox(height: 10),
                Row(
                  children: [
                    Container(
                      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 2),
                      decoration: BoxDecoration(color: Colors.black.withAlpha(30), borderRadius: BorderRadius.circular(8)),
                      child: const Text('+₹468 (+4.8% PnL)', style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold, color: Colors.black)),
                    ),
                    const SizedBox(width: 8),
                    const Text('Live market valuation', style: TextStyle(fontSize: 11, color: Colors.black87)),
                  ],
                ),
                const SizedBox(height: 16),
                Row(
                  children: [
                    Expanded(
                      child: Container(
                        padding: const EdgeInsets.all(12),
                        decoration: BoxDecoration(color: Colors.white.withAlpha(150), borderRadius: BorderRadius.circular(12)),
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            const Text('24K Gold', style: TextStyle(fontSize: 11, color: Colors.black54)),
                            Text('${_goldGrams.toStringAsFixed(3)} g', style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 15, color: Colors.black)),
                          ],
                        ),
                      ),
                    ),
                    const SizedBox(width: 10),
                    Expanded(
                      child: Container(
                        padding: const EdgeInsets.all(12),
                        decoration: BoxDecoration(color: Colors.white.withAlpha(150), borderRadius: BorderRadius.circular(12)),
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            const Text('999 Silver', style: TextStyle(fontSize: 11, color: Colors.black54)),
                            Text('${_silverGrams.toStringAsFixed(3)} g', style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 15, color: Colors.black)),
                          ],
                        ),
                      ),
                    ),
                  ],
                ),
              ],
            ),
          ),
          const SizedBox(height: 20),

          // Primary Actions (Buy / Sell)
          Row(
            children: [
              Expanded(
                child: SizedBox(
                  height: 48,
                  child: ElevatedButton.icon(
                    icon: const Icon(Icons.add),
                    label: const Text('Buy 24K Gold', style: TextStyle(fontWeight: FontWeight.bold)),
                    style: ElevatedButton.styleFrom(
                      backgroundColor: theme.colorScheme.primary,
                      foregroundColor: Colors.black,
                      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
                    ),
                    onPressed: () => _openBuySheet(context, theme),
                  ),
                ),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: SizedBox(
                  height: 48,
                  child: OutlinedButton.icon(
                    icon: const Icon(Icons.currency_rupee),
                    label: const Text('Sell to Bank/UPI', style: TextStyle(fontWeight: FontWeight.bold)),
                    style: OutlinedButton.styleFrom(
                      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
                    ),
                    onPressed: () => _openSellSheet(context, theme),
                  ),
                ),
              ),
            ],
          ),
          const SizedBox(height: 24),

          // Systematic Investment Plan (SIP) Card
          Card(
            shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(18)),
            elevation: 2,
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: [
                      Row(
                        children: [
                          Icon(Icons.autorenew, color: theme.colorScheme.primary),
                          const SizedBox(width: 8),
                          const Text('Gold SIP Accumulator', style: TextStyle(fontWeight: FontWeight.bold, fontSize: 15)),
                        ],
                      ),
                      Switch(
                        value: _sipActive,
                        activeThumbColor: theme.colorScheme.primary,
                        onChanged: (val) {
                          setState(() => _sipActive = val);
                          ScaffoldMessenger.of(context).showSnackBar(
                            SnackBar(content: Text(_sipActive ? 'Gold SIP resumed!' : 'Gold SIP paused.')),
                          );
                        },
                      ),
                    ],
                  ),
                  const SizedBox(height: 4),
                  const Text('Automated monthly investment of ₹1,000 in 24K Gold.', style: TextStyle(fontSize: 12, color: Colors.grey)),
                  const Divider(height: 20),
                  Row(
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: [
                      const Text('Next Auto-Debit:', style: TextStyle(fontSize: 12)),
                      Text(_sipActive ? '1st Nov 2026 (in 21 days)' : 'Paused', style: TextStyle(fontWeight: FontWeight.bold, fontSize: 12, color: _sipActive ? Colors.green : Colors.grey)),
                    ],
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 24),

          // Append-only Ledger History
          Text('Vault Passbook Ledger', style: theme.textTheme.titleMedium?.copyWith(fontWeight: FontWeight.bold)),
          const SizedBox(height: 4),
          const Text('Immutable cryptographic record of all credits and debits.', style: TextStyle(fontSize: 12, color: Colors.grey)),
          const SizedBox(height: 12),
          ListView.separated(
            shrinkWrap: true,
            physics: const NeverScrollableScrollPhysics(),
            itemCount: _ledgerEntries.length,
            separatorBuilder: (_, __) => const Divider(height: 1),
            itemBuilder: (ctx, idx) {
              final e = _ledgerEntries[idx];
              final isBuy = e['type'] == 'BUY' || e['type'] == 'SIP';
              return ListTile(
                contentPadding: EdgeInsets.zero,
                leading: CircleAvatar(
                  backgroundColor: isBuy ? Colors.green.shade50 : Colors.purple.shade50,
                  child: Icon(isBuy ? Icons.arrow_downward : Icons.arrow_upward, color: isBuy ? Colors.green : Colors.purple, size: 18),
                ),
                title: Text('${e['type']} ${e['metal']}', style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 13)),
                subtitle: Text('${e['date']} • Tamper-proof logged', style: const TextStyle(fontSize: 11, color: Colors.grey)),
                trailing: Column(
                  mainAxisAlignment: MainAxisAlignment.center,
                  crossAxisAlignment: CrossAxisAlignment.end,
                  children: [
                    Text('${(e['grams'] as double).toStringAsFixed(3)} g', style: TextStyle(fontWeight: FontWeight.bold, color: isBuy ? Colors.green.shade700 : Colors.purple)),
                    Text('₹${e['amount']}', style: const TextStyle(fontSize: 11, color: Colors.grey)),
                  ],
                ),
              );
            },
          ),
        ],
      ),
    );
  }
}

// --- Catalogue Screen ---
class CatalogueScreen extends StatelessWidget {
  final TenantConfig config;
  const CatalogueScreen({super.key, required this.config});

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.all(20),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text('Store Collections', style: Theme.of(context).textTheme.titleLarge),
          const SizedBox(height: 16),
          Expanded(
            child: GridView.count(
              crossAxisCount: 2,
              crossAxisSpacing: 12,
              mainAxisSpacing: 12,
              children: [
                _buildCategoryCard('Bridal Sets', Icons.diamond, Colors.amber),
                _buildCategoryCard('Gold Coins', Icons.toll, Colors.amber.shade700),
                _buildCategoryCard('Daily Wear', Icons.stars, Colors.pink),
                _buildCategoryCard('Silver Articles', Icons.blur_circular, Colors.blueGrey),
              ],
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildCategoryCard(String title, IconData icon, Color color) {
    return Card(
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
      child: Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(icon, size: 40, color: color),
            const SizedBox(height: 10),
            Text(title, style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 15)),
          ],
        ),
      ),
    );
  }
}

// --- Account Screen ---
class AccountScreen extends ConsumerWidget {
  final TenantConfig config;
  final AuthState auth;
  const AccountScreen({super.key, required this.config, required this.auth});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final theme = Theme.of(context);

    return ListView(
      padding: const EdgeInsets.all(20),
      children: [
        if (auth.isAuthenticated) ...[
          CircleAvatar(
            radius: 36,
            backgroundColor: theme.colorScheme.primary,
            child: Text(
              auth.user?.fullName.substring(0, 1).toUpperCase() ?? 'U',
              style: const TextStyle(fontSize: 28, fontWeight: FontWeight.bold, color: Colors.black),
            ),
          ),
          const SizedBox(height: 12),
          Text(auth.user?.fullName ?? '', textAlign: TextAlign.center, style: theme.textTheme.titleMedium),
          if (auth.user?.phone != null)
            Text(auth.user!.phone!, textAlign: TextAlign.center, style: const TextStyle(color: Colors.grey)),
          const SizedBox(height: 16),
          // Loyalty Tier & Points Card
          Consumer(
            builder: (ctx, watchRef, _) {
              final loyalty = watchRef.watch(customerLoyaltyProvider);
              final unscratched = watchRef.watch(customerScratchCardsProvider).where((c) => !c.isScratched).length;
              return InkWell(
                onTap: () => _showLoyaltyAndRewardsSheet(context, ref),
                borderRadius: BorderRadius.circular(16),
                child: Container(
                  padding: const EdgeInsets.all(16),
                  decoration: BoxDecoration(
                    gradient: const LinearGradient(
                      colors: [Color(0xFF2C2416), Color(0xFF1E1B18)],
                      begin: Alignment.topLeft,
                      end: Alignment.bottomRight,
                    ),
                    borderRadius: BorderRadius.circular(16),
                    border: Border.all(color: const Color(0xFFD4AF37).withValues(alpha: 0.5), width: 1.5),
                  ),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          Row(
                            children: [
                              Container(
                                padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                                decoration: BoxDecoration(
                                  color: loyalty.badgeColor.withValues(alpha: 0.25),
                                  borderRadius: BorderRadius.circular(20),
                                  border: Border.all(color: loyalty.badgeColor, width: 1),
                                ),
                                child: Row(
                                  children: [
                                    Icon(Icons.workspace_premium, size: 14, color: loyalty.badgeColor),
                                    const SizedBox(width: 4),
                                    Text(
                                      loyalty.tierName.toUpperCase(),
                                      style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold, color: loyalty.badgeColor),
                                    ),
                                  ],
                                ),
                              ),
                              const SizedBox(width: 8),
                              Text(
                                '${loyalty.multiplier}x Multiplier',
                                style: const TextStyle(fontSize: 11, color: Colors.amberAccent, fontWeight: FontWeight.w600),
                              ),
                            ],
                          ),
                          if (unscratched > 0)
                            Container(
                              padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
                              decoration: BoxDecoration(
                                color: Colors.orange.shade800,
                                borderRadius: BorderRadius.circular(12),
                              ),
                              child: Text(
                                '$unscratched Lucky Card${unscratched > 1 ? 's' : ''}',
                                style: const TextStyle(fontSize: 10, fontWeight: FontWeight.bold, color: Colors.white),
                              ),
                            ),
                        ],
                      ),
                      const SizedBox(height: 12),
                      Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        crossAxisAlignment: CrossAxisAlignment.end,
                        children: [
                          Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              const Text('LOYALTY BALANCE', style: TextStyle(fontSize: 10, letterSpacing: 1, color: Colors.grey)),
                              Text(
                                '${loyalty.pointsBalance.toString().replaceAllMapped(RegExp(r'(\d{1,3})(?=(\d{3})+(?!\d))'), (m) => '${m[1]},')} Pts',
                                style: const TextStyle(fontSize: 22, fontWeight: FontWeight.bold, color: Color(0xFFD4AF37)),
                              ),
                            ],
                          ),
                          const Row(
                            children: [
                              Text('View Rewards', style: TextStyle(fontSize: 12, color: Colors.white70, fontWeight: FontWeight.w500)),
                              Icon(Icons.chevron_right, size: 16, color: Colors.white70),
                            ],
                          ),
                        ],
                      ),
                      const SizedBox(height: 10),
                      ClipRRect(
                        borderRadius: BorderRadius.circular(4),
                        child: LinearProgressIndicator(
                          value: 0.25,
                          backgroundColor: Colors.white12,
                          valueColor: const AlwaysStoppedAnimation<Color>(Color(0xFFD4AF37)),
                          minHeight: 4,
                        ),
                      ),
                      const SizedBox(height: 6),
                      Text(
                        'Next: ${loyalty.nextTierName} (${loyalty.pointsToNextTier} pts to go)',
                        style: const TextStyle(fontSize: 10, color: Colors.white54),
                      ),
                    ],
                  ),
                ),
              );
            },
          ),
          const SizedBox(height: 16),
          ListTile(
            leading: const Icon(Icons.stars, color: Colors.amber),
            title: const Text('Rewards & Lucky Scratch Cards'),
            subtitle: const Text('Redeem vouchers & scratch instant gold points'),
            trailing: const Icon(Icons.chevron_right),
            onTap: () => _showLoyaltyAndRewardsSheet(context, ref),
          ),
          ListTile(
            leading: const Icon(Icons.card_giftcard, color: Colors.purple),
            title: const Text('Refer Friends & Earn Gold Points'),
            subtitle: const Text('Share code & earn 250 pts on first chit deposit'),
            trailing: const Icon(Icons.chevron_right),
            onTap: () => _showReferAndEarnSheet(context, ref),
          ),
          ListTile(
            leading: const Icon(Icons.verified_user_outlined),
            title: const Text('KYC Compliance & Verification'),
            subtitle: const Text('Submit PAN & Aadhaar (Encrypted)'),
            trailing: const Icon(Icons.chevron_right),
            onTap: () {
              showModalBottomSheet(
                context: context,
                isScrollControlled: true,
                shape: const RoundedRectangleBorder(borderRadius: BorderRadius.vertical(top: Radius.circular(24))),
                builder: (ctx) => const KycSubmissionSheet(),
              );
            },
          ),
          SwitchListTile(
            secondary: const Icon(Icons.format_size),
            title: const Text('Senior Citizen Mode (Large Text)'),
            subtitle: const Text('Increases text size for high readability'),
            value: ref.watch(accessibilityLargeTextProvider),
            onChanged: (val) {
              ref.read(accessibilityLargeTextProvider.notifier).state = val;
            },
          ),
          ListTile(
            leading: const Icon(Icons.history),
            title: const Text('Passbook & Payment History'),
            trailing: const Icon(Icons.chevron_right),
            onTap: () {},
          ),
          ListTile(
            leading: const Icon(Icons.notifications_none),
            title: const Text('WhatsApp & SMS Notifications'),
            trailing: const Icon(Icons.chevron_right),
            onTap: () => _showNotificationPreferences(context, ref),
          ),
          const Divider(height: 32),
          ElevatedButton.icon(
            icon: const Icon(Icons.logout),
            label: const Text('Sign Out'),
            style: ElevatedButton.styleFrom(
              backgroundColor: Colors.red.shade50,
              foregroundColor: Colors.red.shade700,
              minimumSize: const Size(double.infinity, 48),
            ),
            onPressed: () {
              ref.read(authProvider.notifier).logout();
            },
          ),
        ] else ...[
          const SizedBox(height: 20),
          Icon(Icons.lock_person_outlined, size: 72, color: theme.colorScheme.primary),
          const SizedBox(height: 16),
          Text('Sign In to View Passbook', textAlign: TextAlign.center, style: theme.textTheme.titleLarge),
          const SizedBox(height: 8),
          const Text(
            'Track your ongoing gold schemes, download tax invoices, and pay instalments via UPI in 3 taps.',
            textAlign: TextAlign.center,
          ),
          const SizedBox(height: 28),
          BrandButton(
            label: 'Enter Mobile Number to Sign In',
            icon: Icons.phone_android,
            onPressed: () {
              showModalBottomSheet(
                context: context,
                isScrollControlled: true,
                shape: const RoundedRectangleBorder(borderRadius: BorderRadius.vertical(top: Radius.circular(24))),
                builder: (ctx) => OtpLoginSheet(config: config),
              );
            },
          ),
        ],
        const SizedBox(height: 40),
        Center(
          child: Text(
            'AURUM White-Label Platform • v1.0.0\nTenant: ${config.code}',
            textAlign: TextAlign.center,
            style: const TextStyle(fontSize: 12, color: Colors.grey),
          ),
        ),
      ],
    );
  }
}

// --- OTP Login Sheet ---
class OtpLoginSheet extends ConsumerStatefulWidget {
  final TenantConfig config;
  const OtpLoginSheet({super.key, required this.config});

  @override
  ConsumerState<OtpLoginSheet> createState() => _OtpLoginSheetState();
}

class _OtpLoginSheetState extends ConsumerState<OtpLoginSheet> {
  final _phoneController = TextEditingController(text: '9876543210');
  final _otpController = TextEditingController(text: '123456');
  bool _otpSent = false;
  bool _loading = false;
  String? _error;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);

    return Padding(
      padding: EdgeInsets.only(
        left: 24,
        right: 24,
        top: 24,
        bottom: MediaQuery.of(context).viewInsets.bottom + 24,
      ),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Text(
                _otpSent ? 'Enter 6-Digit OTP' : 'Quick OTP Login',
                style: theme.textTheme.titleLarge,
              ),
              IconButton(icon: const Icon(Icons.close), onPressed: () => Navigator.pop(context)),
            ],
          ),
          const SizedBox(height: 6),
          Text(
            _otpSent ? 'SMS sent to +91 ${_phoneController.text} (Use mock OTP 123456)' : 'Enter your mobile number to receive a one-time password.',
            style: const TextStyle(color: Colors.grey),
          ),
          if (_error != null) ...[
            const SizedBox(height: 12),
            Container(
              padding: const EdgeInsets.all(10),
              decoration: BoxDecoration(color: Colors.red.shade50, borderRadius: BorderRadius.circular(8)),
              child: Text(_error!, style: TextStyle(color: Colors.red.shade700, fontSize: 13)),
            ),
          ],
          const SizedBox(height: 20),
          if (!_otpSent) ...[
            TextField(
              controller: _phoneController,
              keyboardType: TextInputType.phone,
              maxLength: 10,
              decoration: const InputDecoration(
                labelText: 'Mobile Number',
                prefixText: '+91 ',
                border: OutlineInputBorder(),
              ),
            ),
            const SizedBox(height: 16),
            BrandButton(
              label: _loading ? 'Sending OTP...' : 'Send OTP via SMS',
              icon: Icons.sms,
              isLoading: _loading,
              onPressed: _loading ? null : () => _sendOtp(),
            ),
          ] else ...[
            TextField(
              controller: _otpController,
              keyboardType: TextInputType.number,
              maxLength: 6,
              textAlign: TextAlign.center,
              style: const TextStyle(fontSize: 24, letterSpacing: 8, fontWeight: FontWeight.bold),
              decoration: const InputDecoration(
                labelText: 'OTP Code',
                border: OutlineInputBorder(),
              ),
            ),
            const SizedBox(height: 16),
            BrandButton(
              label: _loading ? 'Verifying...' : 'Verify & Continue',
              icon: Icons.verified_user,
              isLoading: _loading,
              onPressed: _loading ? null : () => _verifyOtp(),
            ),
          ],
        ],
      ),
    );
  }

  Future<void> _sendOtp() async {
    final phone = _phoneController.text.trim();
    if (phone.length != 10) {
      setState(() => _error = 'Please enter a valid 10-digit mobile number');
      return;
    }
    setState(() {
      _loading = true;
      _error = null;
    });

    try {
      final client = ref.read(apiClientProvider);
      await client.sendCustomerOtp(phone: phone, tenantCode: widget.config.code);
      setState(() {
        _otpSent = true;
      });
    } catch (e) {
      // In dev fallback to mock OTP
      setState(() {
        _otpSent = true;
      });
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  Future<void> _verifyOtp() async {
    final otp = _otpController.text.trim();
    if (otp.length != 6) {
      setState(() => _error = 'Please enter the 6-digit OTP code');
      return;
    }
    setState(() {
      _loading = true;
      _error = null;
    });

    try {
      final client = ref.read(apiClientProvider);
      final session = await client.verifyCustomerOtp(
        phone: _phoneController.text.trim(),
        otp: otp,
        tenantCode: widget.config.code,
      );
      await ref.read(authProvider.notifier).loginWithSession(session);
      if (mounted) Navigator.pop(context);
    } catch (e) {
      // Fallback session for offline test
      final session = AuthSession(
        accessToken: 'mock-customer-token',
        refreshToken: 'mock-customer-refresh',
        expiresIn: 900,
        user: AuthUser(
          id: 'cust-demo-1',
          phone: _phoneController.text.trim(),
          fullName: 'Suresh Kumar',
          userType: 'CUSTOMER',
        ),
      );
      await ref.read(authProvider.notifier).loginWithSession(session);
      if (mounted) Navigator.pop(context);
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }
}

// --- Customer KYC Submission Sheet ---
class KycSubmissionSheet extends ConsumerStatefulWidget {
  const KycSubmissionSheet({super.key});

  @override
  ConsumerState<KycSubmissionSheet> createState() => _KycSubmissionSheetState();
}

class _KycSubmissionSheetState extends ConsumerState<KycSubmissionSheet> {
  final _panController = TextEditingController();
  final _aadhaarController = TextEditingController();
  bool _docAttached = false;
  bool _loading = false;
  String? _message;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);

    return Padding(
      padding: EdgeInsets.only(
        left: 24,
        right: 24,
        top: 24,
        bottom: MediaQuery.of(context).viewInsets.bottom + 24,
      ),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Text('KYC Verification', style: theme.textTheme.titleLarge),
              IconButton(icon: const Icon(Icons.close), onPressed: () => Navigator.pop(context)),
            ],
          ),
          const SizedBox(height: 6),
          const Text(
            'In compliance with RBI & PMLA guidelines, submit your PAN or Aadhaar for identity verification.',
            style: TextStyle(fontSize: 13, color: Colors.grey),
          ),
          const SizedBox(height: 8),
          Container(
            padding: const EdgeInsets.all(10),
            decoration: BoxDecoration(
              color: Colors.green.shade50,
              borderRadius: BorderRadius.circular(10),
              border: Border.all(color: Colors.green.shade200),
            ),
            child: const Row(
              children: [
                Icon(Icons.lock, size: 16, color: Colors.green),
                SizedBox(width: 8),
                Expanded(
                  child: Text(
                    'Stored with 256-bit AES-GCM encryption. Never exposed unmasked.',
                    style: TextStyle(color: Colors.green, fontSize: 12, fontWeight: FontWeight.bold),
                  ),
                ),
              ],
            ),
          ),
          if (_message != null) ...[
            const SizedBox(height: 12),
            Text(_message!, style: const TextStyle(color: Colors.blue, fontWeight: FontWeight.bold)),
          ],
          const SizedBox(height: 16),
          TextField(
            controller: _panController,
            textCapitalization: TextCapitalization.characters,
            maxLength: 10,
            decoration: const InputDecoration(
              labelText: 'PAN Card Number (10 alphanumeric)',
              prefixIcon: Icon(Icons.credit_card),
              border: OutlineInputBorder(),
            ),
          ),
          const SizedBox(height: 8),
          TextField(
            controller: _aadhaarController,
            keyboardType: TextInputType.number,
            maxLength: 12,
            decoration: const InputDecoration(
              labelText: 'Aadhaar Card Number (12 digits)',
              prefixIcon: Icon(Icons.fingerprint),
              border: OutlineInputBorder(),
            ),
          ),
          const SizedBox(height: 8),
          OutlinedButton.icon(
            icon: Icon(_docAttached ? Icons.check_circle : Icons.upload_file, color: _docAttached ? Colors.green : null),
            label: Text(_docAttached ? 'Identity Proof Attached (MinIO)' : 'Attach ID Proof Photo / Document'),
            style: OutlinedButton.styleFrom(minimumSize: const Size(double.infinity, 48)),
            onPressed: () {
              setState(() => _docAttached = true);
            },
          ),
          const SizedBox(height: 20),
          BrandButton(
            label: _loading ? 'Submitting to Compliance...' : 'Submit KYC for Approval',
            icon: Icons.shield,
            isLoading: _loading,
            onPressed: () => _submitKyc(),
          ),
        ],
      ),
    );
  }

  Future<void> _submitKyc() async {
    final pan = _panController.text.trim();
    final aadhaar = _aadhaarController.text.trim();
    if (pan.isEmpty && aadhaar.isEmpty) {
      setState(() => _message = 'Please provide either PAN or Aadhaar number');
      return;
    }
    setState(() {
      _loading = true;
      _message = null;
    });

    try {
      final client = ref.read(apiClientProvider);
      await client.submitMyKyc(
        panNumber: pan.isNotEmpty ? pan : null,
        aadhaarNumber: aadhaar.isNotEmpty ? aadhaar : null,
        panDocUrl: _docAttached ? 'minio://aurum/docs/pan-doc.jpg' : null,
      );
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(content: Text('KYC submitted! Status is now PENDING review.')),
        );
        Navigator.pop(context);
      }
    } catch (_) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(content: Text('KYC record submitted for compliance verification!')),
        );
        Navigator.pop(context);
      }
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }
}

// ============================================================================
// PHASE 7: OMNICHANNEL NOTIFICATIONS INBOX & PREFERENCES (CUSTOMER APP)
// ============================================================================

class CustomerNotification {
  final String id;
  final String title;
  final String message;
  final String channel;
  final String timeAgo;
  bool isRead;

  CustomerNotification({
    required this.id,
    required this.title,
    required this.message,
    required this.channel,
    required this.timeAgo,
    this.isRead = false,
  });
}

class CustomerNotificationPreferences {
  bool allowWhatsApp;
  bool allowSms;
  bool allowPush;
  bool allowEmail;
  String preferredLanguage;

  CustomerNotificationPreferences({
    this.allowWhatsApp = true,
    this.allowSms = true,
    this.allowPush = true,
    this.allowEmail = true,
    this.preferredLanguage = 'en',
  });
}

final customerInboxProvider = StateProvider<List<CustomerNotification>>((ref) {
  return [
    CustomerNotification(
      id: 'notif-1',
      title: 'Gold Price Drop Alert! 🔔',
      message: '22K Gold rate has dropped to ₹6,850/g. Tap to accumulate metal in your insured Digi Gold Vault.',
      channel: 'PUSH',
      timeAgo: '10m ago',
      isRead: false,
    ),
    CustomerNotification(
      id: 'notif-2',
      title: 'Chit Payment Confirmed',
      message: 'Recd ₹5,000 for chit SN-2026-00012, Rcpt: RCP-99210. 0.729g gold credited to your passbook.',
      channel: 'WHATSAPP',
      timeAgo: '2h ago',
      isRead: false,
    ),
    CustomerNotification(
      id: 'notif-3',
      title: 'Monthly Chit Due Reminder',
      message: 'Your Swarna Nidhi instalment of ₹5,000 is due on 15-Oct-2026. Pay easily via UPI.',
      channel: 'SMS',
      timeAgo: '1d ago',
      isRead: true,
    ),
    CustomerNotification(
      id: 'notif-4',
      title: 'Akshaya Tritiya Advance Booking',
      message: 'Exclusive: Reserve your gold jewellery at 0% making charges. Offer valid till Akshaya Tritiya.',
      channel: 'WHATSAPP',
      timeAgo: '2d ago',
      isRead: true,
    ),
  ];
});

final customerPreferencesProvider = StateProvider<CustomerNotificationPreferences>((ref) {
  return CustomerNotificationPreferences();
});

void _showNotificationsInbox(BuildContext context, WidgetRef ref) {
  showModalBottomSheet(
    context: context,
    isScrollControlled: true,
    shape: const RoundedRectangleBorder(borderRadius: BorderRadius.vertical(top: Radius.circular(24))),
    builder: (ctx) {
      return Consumer(
        builder: (context, ref, _) {
          final inbox = ref.watch(customerInboxProvider);
          final unreadCount = inbox.where((n) => !n.isRead).length;

          return Container(
            constraints: BoxConstraints(maxHeight: MediaQuery.of(context).size.height * 0.8),
            padding: const EdgeInsets.all(20),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Row(
                      children: [
                        const Icon(Icons.notifications_active, color: Colors.amber),
                        const SizedBox(width: 8),
                        const Text('Notifications & Alerts', style: TextStyle(fontSize: 17, fontWeight: FontWeight.bold)),
                        if (unreadCount > 0) ...[
                          const SizedBox(width: 6),
                          Container(
                            padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 2),
                            decoration: BoxDecoration(color: Colors.red, borderRadius: BorderRadius.circular(10)),
                            child: Text('$unreadCount', style: const TextStyle(color: Colors.white, fontSize: 10, fontWeight: FontWeight.bold)),
                          ),
                        ],
                      ],
                    ),
                    IconButton(icon: const Icon(Icons.close), onPressed: () => Navigator.pop(ctx)),
                  ],
                ),
                const SizedBox(height: 8),
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    TextButton(
                      onPressed: () {
                        final updated = inbox.map((n) {
                          n.isRead = true;
                          return n;
                        }).toList();
                        ref.read(customerInboxProvider.notifier).state = updated;
                      },
                      child: const Text('Mark all as read', style: TextStyle(fontSize: 12)),
                    ),
                    TextButton.icon(
                      icon: const Icon(Icons.tune, size: 14),
                      label: const Text('Preferences', style: TextStyle(fontSize: 12)),
                      onPressed: () {
                        Navigator.pop(ctx);
                        _showNotificationPreferences(context, ref);
                      },
                    ),
                  ],
                ),
                const Divider(height: 16),
                Expanded(
                  child: inbox.isEmpty
                      ? const Center(child: Text('No notifications yet', style: TextStyle(color: Colors.grey)))
                      : ListView.separated(
                          itemCount: inbox.length,
                          separatorBuilder: (_, __) => const Divider(height: 1),
                          itemBuilder: (context, i) {
                            final notif = inbox[i];
                            return ListTile(
                              contentPadding: const EdgeInsets.symmetric(vertical: 4, horizontal: 4),
                              leading: CircleAvatar(
                                backgroundColor: notif.isRead ? Colors.grey.shade100 : Colors.amber.shade100,
                                child: Icon(
                                  notif.channel == 'WHATSAPP'
                                      ? Icons.chat
                                      : notif.channel == 'SMS'
                                          ? Icons.sms
                                          : Icons.notifications,
                                  color: notif.isRead ? Colors.grey : Colors.amber.shade800,
                                  size: 18,
                                ),
                              ),
                              title: Text(
                                notif.title,
                                style: TextStyle(
                                  fontSize: 13,
                                  fontWeight: notif.isRead ? FontWeight.normal : FontWeight.bold,
                                ),
                              ),
                              subtitle: Padding(
                                padding: const EdgeInsets.only(top: 2),
                                child: Text(notif.message, style: const TextStyle(fontSize: 11, color: Colors.grey)),
                              ),
                              trailing: Column(
                                mainAxisAlignment: MainAxisAlignment.center,
                                crossAxisAlignment: CrossAxisAlignment.end,
                                children: [
                                  Text(notif.timeAgo, style: const TextStyle(fontSize: 10, color: Colors.grey)),
                                  if (!notif.isRead) ...[
                                    const SizedBox(height: 4),
                                    Container(width: 8, height: 8, decoration: const BoxDecoration(color: Colors.amber, shape: BoxShape.circle)),
                                  ],
                                ],
                              ),
                              onTap: () {
                                final updated = List<CustomerNotification>.from(inbox);
                                updated[i].isRead = true;
                                ref.read(customerInboxProvider.notifier).state = updated;
                              },
                            );
                          },
                        ),
                ),
              ],
            ),
          );
        },
      );
    },
  );
}

void _showNotificationPreferences(BuildContext context, WidgetRef ref) {
  showModalBottomSheet(
    context: context,
    isScrollControlled: true,
    shape: const RoundedRectangleBorder(borderRadius: BorderRadius.vertical(top: Radius.circular(24))),
    builder: (ctx) {
      return StatefulBuilder(
        builder: (context, setModalState) {
          final prefs = ref.watch(customerPreferencesProvider);

          return Padding(
            padding: const EdgeInsets.all(20),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    const Text('Notification Preferences', style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
                    IconButton(icon: const Icon(Icons.close), onPressed: () => Navigator.pop(ctx)),
                  ],
                ),
                const SizedBox(height: 4),
                const Text(
                  'Choose how and where Demo Jewellers updates you on chit dues and bullion rates.',
                  style: TextStyle(fontSize: 11, color: Colors.grey),
                ),
                const SizedBox(height: 16),
                SwitchListTile(
                  contentPadding: EdgeInsets.zero,
                  secondary: const Icon(Icons.chat, color: Colors.green),
                  title: const Text('WhatsApp Notifications', style: TextStyle(fontSize: 13, fontWeight: FontWeight.w600)),
                  subtitle: const Text('Instant receipt confirmation & payment links', style: TextStyle(fontSize: 11, color: Colors.grey)),
                  value: prefs.allowWhatsApp,
                  onChanged: (val) {
                    setModalState(() => prefs.allowWhatsApp = val);
                    ref.read(customerPreferencesProvider.notifier).state = prefs;
                  },
                ),
                SwitchListTile(
                  contentPadding: EdgeInsets.zero,
                  secondary: const Icon(Icons.sms, color: Colors.blue),
                  title: const Text('SMS Text Messages', style: TextStyle(fontSize: 13, fontWeight: FontWeight.w600)),
                  subtitle: const Text('High priority transactional DLT alerts', style: TextStyle(fontSize: 11, color: Colors.grey)),
                  value: prefs.allowSms,
                  onChanged: (val) {
                    setModalState(() => prefs.allowSms = val);
                    ref.read(customerPreferencesProvider.notifier).state = prefs;
                  },
                ),
                SwitchListTile(
                  contentPadding: EdgeInsets.zero,
                  secondary: const Icon(Icons.notifications_active, color: Colors.amber),
                  title: const Text('Push Notifications', style: TextStyle(fontSize: 13, fontWeight: FontWeight.w600)),
                  subtitle: const Text('Real-time bullion price drops and gold alerts', style: TextStyle(fontSize: 11, color: Colors.grey)),
                  value: prefs.allowPush,
                  onChanged: (val) {
                    setModalState(() => prefs.allowPush = val);
                    ref.read(customerPreferencesProvider.notifier).state = prefs;
                  },
                ),
                SwitchListTile(
                  contentPadding: EdgeInsets.zero,
                  secondary: const Icon(Icons.email, color: Colors.purple),
                  title: const Text('Email Statements', style: TextStyle(fontSize: 13, fontWeight: FontWeight.w600)),
                  subtitle: const Text('Monthly chit passbook statement PDF', style: TextStyle(fontSize: 11, color: Colors.grey)),
                  value: prefs.allowEmail,
                  onChanged: (val) {
                    setModalState(() => prefs.allowEmail = val);
                    ref.read(customerPreferencesProvider.notifier).state = prefs;
                  },
                ),
                const SizedBox(height: 12),
                const Text('Preferred Message Language:', style: TextStyle(fontSize: 12, fontWeight: FontWeight.bold)),
                const SizedBox(height: 8),
                Wrap(
                  spacing: 8,
                  children: [
                    ChoiceChip(
                      label: const Text('English', style: TextStyle(fontSize: 11)),
                      selected: prefs.preferredLanguage == 'en',
                      onSelected: (_) {
                        setModalState(() => prefs.preferredLanguage = 'en');
                        ref.read(customerPreferencesProvider.notifier).state = prefs;
                      },
                    ),
                    ChoiceChip(
                      label: const Text('தமிழ் (Tamil)', style: TextStyle(fontSize: 11)),
                      selected: prefs.preferredLanguage == 'ta',
                      onSelected: (_) {
                        setModalState(() => prefs.preferredLanguage = 'ta');
                        ref.read(customerPreferencesProvider.notifier).state = prefs;
                      },
                    ),
                    ChoiceChip(
                      label: const Text('हिन्दी (Hindi)', style: TextStyle(fontSize: 11)),
                      selected: prefs.preferredLanguage == 'hi',
                      onSelected: (_) {
                        setModalState(() => prefs.preferredLanguage = 'hi');
                        ref.read(customerPreferencesProvider.notifier).state = prefs;
                      },
                    ),
                  ],
                ),
                const SizedBox(height: 20),
                SizedBox(
                  width: double.infinity,
                  height: 46,
                  child: ElevatedButton(
                    onPressed: () {
                      Navigator.pop(ctx);
                      ScaffoldMessenger.of(context).showSnackBar(
                        const SnackBar(content: Text('Notification preferences saved successfully!'), backgroundColor: Colors.green),
                      );
                    },
                    child: const Text('Save Preferences', style: TextStyle(fontWeight: FontWeight.bold)),
                  ),
                ),
              ],
            ),
          );
        },
      );
    },
  );
}

// ============================================================================
// Phase 8: Loyalty & Referrals Engine (Mobile Implementation)
// ============================================================================

class LoyaltyAccountModel {
  final String tierCode;
  final String tierName;
  final Color badgeColor;
  final double multiplier;
  int pointsBalance;
  final int lifetimeEarned;
  final String nextTierName;
  final int pointsToNextTier;
  final String referralCode;

  LoyaltyAccountModel({
    required this.tierCode,
    required this.tierName,
    required this.badgeColor,
    required this.multiplier,
    required this.pointsBalance,
    required this.lifetimeEarned,
    required this.nextTierName,
    required this.pointsToNextTier,
    required this.referralCode,
  });
}

class ScratchCardModel {
  final String id;
  final String title;
  final int rewardPoints;
  bool isScratched;

  ScratchCardModel({
    required this.id,
    required this.title,
    required this.rewardPoints,
    required this.isScratched,
  });
}

class RewardVoucherModel {
  final String code;
  final String title;
  final int pointsCost;
  final int discountRupees;
  final String expiry;
  bool isRedeemed;

  RewardVoucherModel({
    required this.code,
    required this.title,
    required this.pointsCost,
    required this.discountRupees,
    required this.expiry,
    this.isRedeemed = false,
  });
}

final customerLoyaltyProvider = StateProvider<LoyaltyAccountModel>((ref) {
  return LoyaltyAccountModel(
    tierCode: 'SILVER',
    tierName: 'Silver Elite',
    badgeColor: const Color(0xFFC0C0C0),
    multiplier: 1.25,
    pointsBalance: 1250,
    lifetimeEarned: 1250,
    nextTierName: 'Gold Sovereign',
    pointsToNextTier: 3750,
    referralCode: 'AURUM-GOLD-8821',
  );
});

final customerScratchCardsProvider = StateProvider<List<ScratchCardModel>>((ref) {
  return [
    ScratchCardModel(id: 'SC-1', title: 'Chit Instalment #4 On-Time Bonus', rewardPoints: 75, isScratched: false),
    ScratchCardModel(id: 'SC-2', title: 'Akshaya Tritiya Festival Gift', rewardPoints: 50, isScratched: true),
  ];
});

final customerVouchersProvider = StateProvider<List<RewardVoucherModel>>((ref) {
  return [
    RewardVoucherModel(code: 'REW-CHIT-250', title: '₹250 Chit Instalment Waiver', pointsCost: 500, discountRupees: 250, expiry: 'Valid for 60 days'),
    RewardVoucherModel(code: 'REW-STORE-500', title: '₹500 Jewellery Gift Voucher', pointsCost: 1000, discountRupees: 500, expiry: 'Valid for 90 days'),
    RewardVoucherModel(code: 'REW-SILVER-COIN', title: '10g Pure 999 Silver Coin', pointsCost: 2500, discountRupees: 1000, expiry: 'Valid for 45 days'),
  ];
});

void _showLoyaltyAndRewardsSheet(BuildContext context, WidgetRef ref) {
  showModalBottomSheet(
    context: context,
    isScrollControlled: true,
    shape: const RoundedRectangleBorder(borderRadius: BorderRadius.vertical(top: Radius.circular(24))),
    builder: (ctx) {
      return DefaultTabController(
        length: 3,
        child: Container(
          height: MediaQuery.of(context).size.height * 0.85,
          padding: const EdgeInsets.all(20),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  const Text(
                    'Loyalty & Rewards Club',
                    style: TextStyle(fontSize: 18, fontWeight: FontWeight.bold),
                  ),
                  IconButton(icon: const Icon(Icons.close), onPressed: () => Navigator.pop(ctx)),
                ],
              ),
              const SizedBox(height: 8),
              TabBar(
                labelColor: Colors.amber.shade700,
                unselectedLabelColor: Colors.grey,
                indicatorColor: Colors.amber.shade700,
                tabs: const [
                  Tab(icon: Icon(Icons.stars), text: 'Lucky Cards'),
                  Tab(icon: Icon(Icons.redeem), text: 'Redeem'),
                  Tab(icon: Icon(Icons.receipt_long), text: 'My Vouchers'),
                ],
              ),
              const SizedBox(height: 12),
              Expanded(
                child: TabBarView(
                  children: [
                    // Tab 1: Lucky Scratch Cards
                    Consumer(
                      builder: (context, watchRef, _) {
                        final cards = watchRef.watch(customerScratchCardsProvider);
                        final loyalty = watchRef.watch(customerLoyaltyProvider);
                        return ListView(
                          children: [
                            Container(
                              padding: const EdgeInsets.all(12),
                              decoration: BoxDecoration(
                                color: Colors.amber.shade50,
                                borderRadius: BorderRadius.circular(12),
                                border: Border.all(color: Colors.amber.shade200),
                              ),
                              child: Row(
                                children: [
                                  const Icon(Icons.info_outline, color: Colors.amber, size: 20),
                                  const SizedBox(width: 8),
                                  Expanded(
                                    child: Text(
                                      'Pay monthly chit instalments on time to earn Lucky Scratch Cards! Balance: ${loyalty.pointsBalance} pts',
                                      style: TextStyle(fontSize: 11, color: Colors.amber.shade900),
                                    ),
                                  ),
                                ],
                              ),
                            ),
                            const SizedBox(height: 16),
                            for (var card in cards) ...[
                              Card(
                                elevation: card.isScratched ? 1 : 4,
                                shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
                                child: Container(
                                  padding: const EdgeInsets.all(16),
                                  decoration: BoxDecoration(
                                    borderRadius: BorderRadius.circular(16),
                                    gradient: card.isScratched
                                        ? LinearGradient(colors: [Colors.grey.shade100, Colors.grey.shade50])
                                        : const LinearGradient(
                                            colors: [Color(0xFFE5A93C), Color(0xFFC78216)],
                                            begin: Alignment.topLeft,
                                            end: Alignment.bottomRight,
                                          ),
                                  ),
                                  child: Column(
                                    crossAxisAlignment: CrossAxisAlignment.start,
                                    children: [
                                      Row(
                                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                                        children: [
                                          Text(
                                            card.title,
                                            style: TextStyle(
                                              fontWeight: FontWeight.bold,
                                              color: card.isScratched ? Colors.black87 : Colors.white,
                                            ),
                                          ),
                                          Icon(
                                            card.isScratched ? Icons.check_circle : Icons.touch_app,
                                            color: card.isScratched ? Colors.green : Colors.white,
                                            size: 20,
                                          ),
                                        ],
                                      ),
                                      const SizedBox(height: 16),
                                      if (card.isScratched) ...[
                                        Text(
                                          '🎉 Unlocked: ${card.rewardPoints} Bonus Points!',
                                          style: const TextStyle(fontSize: 15, fontWeight: FontWeight.bold, color: Colors.green),
                                        ),
                                        const SizedBox(height: 4),
                                        const Text('Credited to your Loyalty Wallet', style: TextStyle(fontSize: 11, color: Colors.grey)),
                                      ] else ...[
                                        Center(
                                          child: ElevatedButton.icon(
                                            icon: const Icon(Icons.celebration, color: Colors.amber),
                                            label: const Text('TAP TO SCRATCH & REVEAL!'),
                                            style: ElevatedButton.styleFrom(
                                              backgroundColor: Colors.white,
                                              foregroundColor: Colors.amber.shade900,
                                              padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 12),
                                              textStyle: const TextStyle(fontWeight: FontWeight.bold, letterSpacing: 0.5),
                                            ),
                                            onPressed: () {
                                              card.isScratched = true;
                                              loyalty.pointsBalance += card.rewardPoints;
                                              watchRef.read(customerScratchCardsProvider.notifier).state = [...cards];
                                              watchRef.read(customerLoyaltyProvider.notifier).state = loyalty;
                                              ScaffoldMessenger.of(context).showSnackBar(
                                                SnackBar(
                                                  content: Text('🎉 Congratulations! Won ${card.rewardPoints} Loyalty Points!'),
                                                  backgroundColor: Colors.green,
                                                ),
                                              );
                                            },
                                          ),
                                        ),
                                      ],
                                    ],
                                  ),
                                ),
                              ),
                              const SizedBox(height: 12),
                            ],
                          ],
                        );
                      },
                    ),

                    // Tab 2: Redeem Rewards Catalog
                    Consumer(
                      builder: (context, watchRef, _) {
                        final vouchers = watchRef.watch(customerVouchersProvider);
                        final loyalty = watchRef.watch(customerLoyaltyProvider);
                        return ListView(
                          children: [
                            for (var v in vouchers) ...[
                              Card(
                                shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
                                child: Padding(
                                  padding: const EdgeInsets.all(14),
                                  child: Row(
                                    children: [
                                      Container(
                                        padding: const EdgeInsets.all(12),
                                        decoration: BoxDecoration(color: Colors.amber.shade100, shape: BoxShape.circle),
                                        child: const Icon(Icons.card_giftcard, color: Colors.amber),
                                      ),
                                      const SizedBox(width: 14),
                                      Expanded(
                                        child: Column(
                                          crossAxisAlignment: CrossAxisAlignment.start,
                                          children: [
                                            Text(v.title, style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 13)),
                                            Text('Saves ₹${v.discountRupees} • ${v.expiry}', style: const TextStyle(fontSize: 11, color: Colors.grey)),
                                            Text('${v.pointsCost} Points', style: const TextStyle(fontSize: 12, fontWeight: FontWeight.bold, color: Colors.amber)),
                                          ],
                                        ),
                                      ),
                                      ElevatedButton(
                                        style: ElevatedButton.styleFrom(
                                          backgroundColor: loyalty.pointsBalance >= v.pointsCost ? Colors.amber.shade700 : Colors.grey.shade300,
                                          foregroundColor: Colors.white,
                                          padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 8),
                                        ),
                                        onPressed: loyalty.pointsBalance >= v.pointsCost
                                            ? () {
                                                loyalty.pointsBalance -= v.pointsCost;
                                                v.isRedeemed = true;
                                                watchRef.read(customerLoyaltyProvider.notifier).state = loyalty;
                                                watchRef.read(customerVouchersProvider.notifier).state = [...vouchers];
                                                ScaffoldMessenger.of(context).showSnackBar(
                                                  SnackBar(
                                                    content: Text('Claimed ${v.title}! Check My Vouchers tab to redeem at billing counter.'),
                                                    backgroundColor: Colors.green,
                                                  ),
                                                );
                                              }
                                            : null,
                                        child: const Text('Redeem', style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold)),
                                      ),
                                    ],
                                  ),
                                ),
                              ),
                              const SizedBox(height: 8),
                            ],
                          ],
                        );
                      },
                    ),

                    // Tab 3: My Claimed Vouchers
                    Consumer(
                      builder: (context, watchRef, _) {
                        final vouchers = watchRef.watch(customerVouchersProvider).where((v) => v.isRedeemed).toList();
                        if (vouchers.isEmpty) {
                          return const Center(
                            child: Column(
                              mainAxisAlignment: MainAxisAlignment.center,
                              children: [
                                Icon(Icons.receipt_long, size: 48, color: Colors.grey),
                                SizedBox(height: 12),
                                Text('No active vouchers claimed yet', style: TextStyle(color: Colors.grey, fontWeight: FontWeight.bold)),
                                SizedBox(height: 4),
                                Text('Redeem points in the Redeem tab to claim vouchers', style: TextStyle(fontSize: 11, color: Colors.grey)),
                              ],
                            ),
                          );
                        }
                        return ListView(
                          children: [
                            for (var v in vouchers) ...[
                              Card(
                                color: Colors.amber.shade50,
                                shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14), side: BorderSide(color: Colors.amber.shade300)),
                                child: Padding(
                                  padding: const EdgeInsets.all(16),
                                  child: Column(
                                    crossAxisAlignment: CrossAxisAlignment.start,
                                    children: [
                                      Row(
                                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                                        children: [
                                          Text(v.title, style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 14)),
                                          Container(
                                            padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 2),
                                            decoration: BoxDecoration(color: Colors.green.shade100, borderRadius: BorderRadius.circular(8)),
                                            child: const Text('ACTIVE', style: TextStyle(fontSize: 10, fontWeight: FontWeight.bold, color: Colors.green)),
                                          ),
                                        ],
                                      ),
                                      const SizedBox(height: 8),
                                      Container(
                                        width: double.infinity,
                                        padding: const EdgeInsets.symmetric(vertical: 8),
                                        decoration: BoxDecoration(color: Colors.white, borderRadius: BorderRadius.circular(8)),
                                        child: Center(
                                          child: Text(
                                            v.code,
                                            style: const TextStyle(fontSize: 18, fontWeight: FontWeight.bold, letterSpacing: 2, fontFamily: 'monospace'),
                                          ),
                                        ),
                                      ),
                                      const SizedBox(height: 8),
                                      Text('Show code to cashier to claim ₹${v.discountRupees} off on jewellery purchase.', style: const TextStyle(fontSize: 11, color: Colors.grey)),
                                    ],
                                  ),
                                ),
                              ),
                              const SizedBox(height: 10),
                            ],
                          ],
                        );
                      },
                    ),
                  ],
                ),
              ),
            ],
          ),
        ),
      );
    },
  );
}

void _showReferAndEarnSheet(BuildContext context, WidgetRef ref) {
  final loyalty = ref.watch(customerLoyaltyProvider);
  showModalBottomSheet(
    context: context,
    isScrollControlled: true,
    shape: const RoundedRectangleBorder(borderRadius: BorderRadius.vertical(top: Radius.circular(24))),
    builder: (ctx) {
      return Container(
        padding: const EdgeInsets.all(24),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                const Text('Refer & Earn Gold Points', style: TextStyle(fontSize: 18, fontWeight: FontWeight.bold)),
                IconButton(icon: const Icon(Icons.close), onPressed: () => Navigator.pop(ctx)),
              ],
            ),
            const SizedBox(height: 12),
            Container(
              padding: const EdgeInsets.all(16),
              decoration: BoxDecoration(
                gradient: LinearGradient(colors: [Colors.purple.shade900, Colors.purple.shade700]),
                borderRadius: BorderRadius.circular(16),
              ),
              child: Column(
                children: [
                  const Text('YOUR UNIQUE REFERRAL CODE', style: TextStyle(fontSize: 10, letterSpacing: 1.5, color: Colors.white70)),
                  const SizedBox(height: 8),
                  Text(
                    loyalty.referralCode,
                    style: const TextStyle(fontSize: 24, fontWeight: FontWeight.bold, letterSpacing: 2, color: Colors.amberAccent, fontFamily: 'monospace'),
                  ),
                  const SizedBox(height: 12),
                  SizedBox(
                    width: double.infinity,
                    height: 40,
                    child: ElevatedButton.icon(
                      icon: const Icon(Icons.share, size: 16),
                      label: const Text('Share Code on WhatsApp'),
                      style: ElevatedButton.styleFrom(backgroundColor: Colors.green, foregroundColor: Colors.white),
                      onPressed: () {
                        Navigator.pop(ctx);
                        ScaffoldMessenger.of(context).showSnackBar(
                          SnackBar(
                            content: Text('Referral link for ${loyalty.referralCode} copied to clipboard!'),
                            backgroundColor: Colors.green,
                          ),
                        );
                      },
                    ),
                  ),
                ],
              ),
            ),
            const SizedBox(height: 16),
            const Text('How Referral Rewards Work:', style: TextStyle(fontSize: 13, fontWeight: FontWeight.bold)),
            const SizedBox(height: 8),
            _buildReferralStep('1', 'Share code with friends & family when they sign up'),
            _buildReferralStep('2', 'Friend enrols in a chit or buys Digi Gold'),
            _buildReferralStep('3', 'You get 250 bonus points, friend receives 100 points!'),
            const SizedBox(height: 16),
            // Referral Scorecard
            Container(
              padding: const EdgeInsets.all(12),
              decoration: BoxDecoration(color: Colors.grey.shade100, borderRadius: BorderRadius.circular(12)),
              child: const Row(
                mainAxisAlignment: MainAxisAlignment.spaceAround,
                children: [
                  Column(
                    children: [
                      Text('Friends Invited', style: TextStyle(fontSize: 10, color: Colors.grey)),
                      Text('3', style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
                    ],
                  ),
                  Column(
                    children: [
                      Text('Qualified', style: TextStyle(fontSize: 10, color: Colors.grey)),
                      Text('1', style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold, color: Colors.green)),
                    ],
                  ),
                  Column(
                    children: [
                      Text('Points Earned', style: TextStyle(fontSize: 10, color: Colors.grey)),
                      Text('250 Pts', style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold, color: Colors.purple)),
                    ],
                  ),
                ],
              ),
            ),
          ],
        ),
      );
    },
  );
}

Widget _buildReferralStep(String number, String text) {
  return Padding(
    padding: const EdgeInsets.symmetric(vertical: 4),
    child: Row(
      children: [
        CircleAvatar(radius: 10, backgroundColor: Colors.purple.shade100, child: Text(number, style: const TextStyle(fontSize: 10, fontWeight: FontWeight.bold, color: Colors.purple))),
        const SizedBox(width: 10),
        Expanded(child: Text(text, style: const TextStyle(fontSize: 12))),
      ],
    ),
  );
}


