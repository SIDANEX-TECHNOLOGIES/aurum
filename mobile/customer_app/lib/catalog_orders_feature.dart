import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:core_domain/core_domain.dart';

// --- Domain Models ---

class PriceBreakdown {
  final int metalRatePaisePerGram;
  final int metalPricePaise;
  final int makingChargePaise;
  final int stonePricePaise;
  final int subtotalPaise;
  final int gstPaise;
  final int totalPricePaise;

  const PriceBreakdown({
    required this.metalRatePaisePerGram,
    required this.metalPricePaise,
    required this.makingChargePaise,
    required this.stonePricePaise,
    required this.subtotalPaise,
    required this.gstPaise,
    required this.totalPricePaise,
  });
}

class CatalogItem {
  final String id;
  final String name;
  final String sku;
  final String category;
  final String metal; // GOLD, SILVER
  final String purity; // 22K, 24K, 18K, 999
  final double grossWeightGrams;
  final double stoneWeightGrams;
  final double netWeightGrams;
  final String makingChargeType; // PERCENTAGE, PER_GRAM, FLAT_AMOUNT
  final double makingChargeValue;
  final int stonePricePaise;
  final int stockQuantity;
  final String description;
  final String? tryonType; // NECKLACE, EARRING, RING
  final IconData icon;

  const CatalogItem({
    required this.id,
    required this.name,
    required this.sku,
    required this.category,
    required this.metal,
    required this.purity,
    required this.grossWeightGrams,
    this.stoneWeightGrams = 0.0,
    required this.netWeightGrams,
    required this.makingChargeType,
    required this.makingChargeValue,
    this.stonePricePaise = 0,
    required this.stockQuantity,
    required this.description,
    this.tryonType,
    required this.icon,
  });

  PriceBreakdown calculatePrice({
    int gold24kRatePaise = 780000,
    int gold22kRatePaise = 715000,
    int gold18kRatePaise = 585000,
    int silver999RatePaise = 9500,
  }) {
    int ratePaise = 0;
    if (metal == 'GOLD') {
      if (purity.contains('24')) {
        ratePaise = gold24kRatePaise;
      } else if (purity.contains('18')) {
        ratePaise = gold18kRatePaise;
      } else {
        ratePaise = gold22kRatePaise;
      }
    } else {
      ratePaise = silver999RatePaise;
    }

    final metalPricePaise = (netWeightGrams * ratePaise).round();

    int makingChargePaise = 0;
    if (makingChargeType == 'PERCENTAGE') {
      makingChargePaise = (metalPricePaise * (makingChargeValue / 100.0)).round();
    } else if (makingChargeType == 'PER_GRAM') {
      makingChargePaise = (netWeightGrams * makingChargeValue).round();
    } else {
      makingChargePaise = makingChargeValue.round();
    }

    final subtotalPaise = metalPricePaise + makingChargePaise + stonePricePaise;
    final gstPaise = (subtotalPaise * 0.03).round();
    final totalPricePaise = subtotalPaise + gstPaise;

    return PriceBreakdown(
      metalRatePaisePerGram: ratePaise,
      metalPricePaise: metalPricePaise,
      makingChargePaise: makingChargePaise,
      stonePricePaise: stonePricePaise,
      subtotalPaise: subtotalPaise,
      gstPaise: gstPaise,
      totalPricePaise: totalPricePaise,
    );
  }
}

class CustomerOrderItem {
  final String productId;
  final String productName;
  final int quantity;
  final double netWeightGrams;
  final int metalRatePaisePerGram;
  final int makingChargePaise;
  final int gstPaise;
  final int totalPricePaise;

  const CustomerOrderItem({
    required this.productId,
    required this.productName,
    required this.quantity,
    required this.netWeightGrams,
    required this.metalRatePaisePerGram,
    required this.makingChargePaise,
    required this.gstPaise,
    required this.totalPricePaise,
  });
}

class OrderTimelineMilestone {
  final String status;
  final String timestamp;
  final String note;

  const OrderTimelineMilestone({
    required this.status,
    required this.timestamp,
    required this.note,
  });
}

class CustomerOrder {
  final String id;
  final String orderNumber;
  final String createdAt;
  final String customerName;
  final String customerPhone;
  final String shippingAddress;
  final String shippingCity;
  final String shippingPincode;
  final List<CustomerOrderItem> items;
  final int grossAmountPaise;
  final int voucherDiscountPaise;
  final String? voucherCode;
  final int netPayablePaise;
  final String orderStatus; // PLACED, CONFIRMED, PACKED, SHIPPED, DELIVERED
  final String? courierPartner;
  final String? trackingAwb;
  final List<OrderTimelineMilestone> timeline;

  const CustomerOrder({
    required this.id,
    required this.orderNumber,
    required this.createdAt,
    required this.customerName,
    required this.customerPhone,
    required this.shippingAddress,
    required this.shippingCity,
    required this.shippingPincode,
    required this.items,
    required this.grossAmountPaise,
    this.voucherDiscountPaise = 0,
    this.voucherCode,
    required this.netPayablePaise,
    required this.orderStatus,
    this.courierPartner,
    this.trackingAwb,
    required this.timeline,
  });
}

// --- Riverpod State Providers ---

final catalogProductsProvider = StateProvider<List<CatalogItem>>((ref) {
  return [
    const CatalogItem(
      id: 'prod-1',
      name: 'Royal Heritage Temple Necklace',
      sku: 'SKU-NECK-001',
      category: 'Necklaces',
      metal: 'GOLD',
      purity: '22K (916 Hallmark)',
      grossWeightGrams: 28.500,
      stoneWeightGrams: 0.0,
      netWeightGrams: 28.500,
      makingChargeType: 'PERCENTAGE',
      makingChargeValue: 12.0,
      stonePricePaise: 0,
      stockQuantity: 4,
      description: 'Intricately handcrafted 22K Lakshmi temple design with antique matte gold finish and BIS Hallmark.',
      tryonType: 'NECKLACE',
      icon: Icons.diamond_outlined,
    ),
    const CatalogItem(
      id: 'prod-2',
      name: 'Peacock Blossom Bridal Bangles (Pair)',
      sku: 'SKU-BANG-002',
      category: 'Bangles',
      metal: 'GOLD',
      purity: '22K (916 Hallmark)',
      grossWeightGrams: 32.000,
      stoneWeightGrams: 0.0,
      netWeightGrams: 32.000,
      makingChargeType: 'PERCENTAGE',
      makingChargeValue: 10.5,
      stonePricePaise: 0,
      stockQuantity: 6,
      description: 'Pair of traditional openable kadas with auspicious floral and peacock carvings in pure 22K gold.',
      tryonType: 'BANGLES',
      icon: Icons.circle_outlined,
    ),
    const CatalogItem(
      id: 'prod-3',
      name: 'Eternal Solitaire Diamond Ring',
      sku: 'SKU-RING-003',
      category: 'Rings',
      metal: 'GOLD',
      purity: '18K (750 Rose Gold)',
      grossWeightGrams: 4.500,
      stoneWeightGrams: 0.300,
      netWeightGrams: 4.200,
      makingChargeType: 'PERCENTAGE',
      makingChargeValue: 14.0,
      stonePricePaise: 2500000, // ₹25,000 diamond
      stockQuantity: 8,
      description: 'IGI Certified VVS-EF brilliant cut diamond set in 18K hallmarked rose gold band.',
      tryonType: 'RING',
      icon: Icons.star_border,
    ),
    const CatalogItem(
      id: 'prod-4',
      name: '24K Goddess Lakshmi Gold Coin (10g)',
      sku: 'SKU-COIN-004',
      category: 'Coins & Bullion',
      metal: 'GOLD',
      purity: '24K (999 Pure)',
      grossWeightGrams: 10.000,
      stoneWeightGrams: 0.0,
      netWeightGrams: 10.000,
      makingChargeType: 'PERCENTAGE',
      makingChargeValue: 3.0,
      stonePricePaise: 0,
      stockQuantity: 15,
      description: 'Tamper-evident assay blister card certified 999 fineness 24 Karat gold coin for gifting and investment.',
      tryonType: null,
      icon: Icons.toll_outlined,
    ),
    const CatalogItem(
      id: 'prod-5',
      name: 'Auspicious Silver Puja Bowl & Spoon',
      sku: 'SKU-SILV-005',
      category: 'Silver Articles',
      metal: 'SILVER',
      purity: '999 Fine Silver',
      grossWeightGrams: 150.000,
      stoneWeightGrams: 0.0,
      netWeightGrams: 150.000,
      makingChargeType: 'PER_GRAM',
      makingChargeValue: 800.0, // ₹8/g (800 paise)
      stonePricePaise: 0,
      stockQuantity: 10,
      description: 'Handcrafted pure 999 fine silver bowl with embossed floral rims for sacred festive occasions.',
      tryonType: null,
      icon: Icons.blur_circular,
    ),
  ];
});

final customerStoreOrdersProvider = StateProvider<List<CustomerOrder>>((ref) {
  return [
    CustomerOrder(
      id: 'ord-seed-1',
      orderNumber: 'AUR-ORD-2026-10482',
      createdAt: '10 Oct 2026, 04:30 PM',
      customerName: 'Sivasarathy V',
      customerPhone: '9876543210',
      shippingAddress: '42, Cathedral Road, Gopalapuram',
      shippingCity: 'Chennai',
      shippingPincode: '600086',
      items: const [
        CustomerOrderItem(
          productId: 'prod-4',
          productName: '24K Goddess Lakshmi Gold Coin (10g)',
          quantity: 1,
          netWeightGrams: 10.000,
          metalRatePaisePerGram: 780000,
          makingChargePaise: 234000,
          gstPaise: 241020,
          totalPricePaise: 8275020, // ₹82,750
        )
      ],
      grossAmountPaise: 8275020,
      voucherDiscountPaise: 2500000, // ₹25,000 savings scheme voucher applied
      voucherCode: 'VOUCH-MOCK-25K',
      netPayablePaise: 5775020,
      orderStatus: 'SHIPPED',
      courierPartner: 'BVC Secure Armoured Logistics',
      trackingAwb: 'BVC-CHE-2026-99381',
      timeline: const [
        OrderTimelineMilestone(
          status: 'SHIPPED',
          timestamp: '11 Oct 2026, 02:15 AM',
          note: 'Armed Transit Vehicle in transit to Chennai Delivery Hub with GPS seal #77291',
        ),
        OrderTimelineMilestone(
          status: 'PACKED',
          timestamp: '10 Oct 2026, 07:00 PM',
          note: 'Barcoded tamper-proof security bag sealed & insured with New India Assurance',
        ),
        OrderTimelineMilestone(
          status: 'CONFIRMED',
          timestamp: '10 Oct 2026, 05:00 PM',
          note: 'Matured Gold Scheme voucher VOUCH-MOCK-25K verified & applied. Bullion reserved in vault.',
        ),
        OrderTimelineMilestone(
          status: 'PLACED',
          timestamp: '10 Oct 2026, 04:30 PM',
          note: 'Order successfully placed via Customer App with live bullion price lock',
        ),
      ],
    ),
  ];
});

final selectedCatalogCategoryProvider = StateProvider<String>((ref) => 'All');

// --- Helper Functions ---

String formatCurrencyPaise(int paise) {
  final rupees = (paise / 100.0).round();
  return rupees.toString().replaceAllMapped(
        RegExp(r'(\d{1,3})(?=(\d{3})+(?!\d))'),
        (match) => '${match[1]},',
      );
}

// --- Main Store Catalogue Widget ---

class StoreCatalogueScreen extends ConsumerWidget {
  final TenantConfig config;
  const StoreCatalogueScreen({super.key, required this.config});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final theme = Theme.of(context);
    final products = ref.watch(catalogProductsProvider);
    final selectedCategory = ref.watch(selectedCatalogCategoryProvider);
    final orders = ref.watch(customerStoreOrdersProvider);

    final categories = ['All', 'Necklaces', 'Bangles', 'Rings', 'Coins & Bullion', 'Silver Articles'];

    final filteredProducts = selectedCategory == 'All'
        ? products
        : products.where((p) => p.category == selectedCategory).toList();

    return Scaffold(
      backgroundColor: theme.scaffoldBackgroundColor,
      appBar: AppBar(
        title: Text('${config.displayName} Jewellery', style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 18)),
        actions: [
          IconButton(
            tooltip: 'My Orders & Bullion Tracking',
            icon: Stack(
              clipBehavior: Clip.none,
              children: [
                const Icon(Icons.local_shipping_outlined),
                if (orders.isNotEmpty)
                  Positioned(
                    right: -2,
                    top: -2,
                    child: Container(
                      padding: const EdgeInsets.all(4),
                      decoration: const BoxDecoration(color: Colors.amber, shape: BoxShape.circle),
                      child: Text(
                        '${orders.length}',
                        style: const TextStyle(fontSize: 10, fontWeight: FontWeight.bold, color: Colors.black),
                      ),
                    ),
                  ),
              ],
            ),
            onPressed: () => showCustomerOrdersSheet(context, ref),
          ),
        ],
      ),
      body: CustomScrollView(
        slivers: [
          // Live Bullion Rate Ticker Header
          SliverToBoxAdapter(
            child: Container(
              margin: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
              padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
              decoration: BoxDecoration(
                gradient: const LinearGradient(
                  colors: [Color(0xFF2C2416), Color(0xFF1E1B18)],
                  begin: Alignment.topLeft,
                  end: Alignment.bottomRight,
                ),
                borderRadius: BorderRadius.circular(16),
                border: Border.all(color: const Color(0xFFD4AF37).withValues(alpha: 0.4)),
              ),
              child: Row(
                mainAxisAlignment: MainAxisAlignment.spaceAround,
                children: [
                  _buildRateTickerItem('GOLD 22K (916)', '₹7,150 /g', Icons.trending_up, Colors.amber),
                  Container(height: 28, width: 1, color: Colors.white24),
                  _buildRateTickerItem('GOLD 24K (999)', '₹7,800 /g', Icons.trending_up, Colors.amberAccent),
                  Container(height: 28, width: 1, color: Colors.white24),
                  _buildRateTickerItem('SILVER 999', '₹95.0 /g', Icons.trending_up, Colors.blueGrey.shade200),
                ],
              ),
            ),
          ),

          // Categories Filter Horizontal Bar
          SliverToBoxAdapter(
            child: SizedBox(
              height: 48,
              child: ListView.separated(
                scrollDirection: Axis.horizontal,
                padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 6),
                itemCount: categories.length,
                separatorBuilder: (_, __) => const SizedBox(width: 8),
                itemBuilder: (context, index) {
                  final cat = categories[index];
                  final isSelected = cat == selectedCategory;
                  return ChoiceChip(
                    label: Text(cat, style: TextStyle(fontSize: 12, fontWeight: isSelected ? FontWeight.bold : FontWeight.normal)),
                    selected: isSelected,
                    selectedColor: Colors.amber.shade700,
                    backgroundColor: theme.cardColor,
                    onSelected: (_) => ref.read(selectedCatalogCategoryProvider.notifier).state = cat,
                  );
                },
              ),
            ),
          ),

          // Products List
          SliverPadding(
            padding: const EdgeInsets.all(16),
            sliver: SliverList(
              delegate: SliverChildBuilderDelegate(
                (context, index) {
                  final product = filteredProducts[index];
                  final price = product.calculatePrice();
                  return _buildProductCard(context, ref, product, price);
                },
                childCount: filteredProducts.length,
              ),
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildRateTickerItem(String label, String rate, IconData icon, Color color) {
    return Column(
      mainAxisSize: MainAxisSize.min,
      children: [
        Text(label, style: const TextStyle(fontSize: 9, letterSpacing: 0.5, color: Colors.white70, fontWeight: FontWeight.bold)),
        const SizedBox(height: 2),
        Row(
          children: [
            Icon(icon, size: 12, color: color),
            const SizedBox(width: 3),
            Text(rate, style: TextStyle(fontSize: 12, fontWeight: FontWeight.bold, color: color)),
          ],
        ),
      ],
    );
  }

  Widget _buildProductCard(BuildContext context, WidgetRef ref, CatalogItem product, PriceBreakdown price) {
    return Container(
      margin: const EdgeInsets.only(bottom: 16),
      decoration: BoxDecoration(
        color: Theme.of(context).cardColor,
        borderRadius: BorderRadius.circular(18),
        border: Border.all(color: Colors.grey.withValues(alpha: 0.15)),
        boxShadow: [
          BoxShadow(
            color: Colors.black.withValues(alpha: 0.04),
            blurRadius: 8,
            offset: const Offset(0, 3),
          )
        ],
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          // Card Header with Icon / Metal / Try-on Tag
          Padding(
            padding: const EdgeInsets.all(14),
            child: Row(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Container(
                  width: 52,
                  height: 52,
                  decoration: BoxDecoration(
                    color: product.metal == 'GOLD' ? Colors.amber.shade50 : Colors.blueGrey.shade50,
                    borderRadius: BorderRadius.circular(14),
                    border: Border.all(
                      color: product.metal == 'GOLD' ? Colors.amber.shade300 : Colors.blueGrey.shade300,
                    ),
                  ),
                  child: Icon(
                    product.icon,
                    size: 28,
                    color: product.metal == 'GOLD' ? Colors.amber.shade800 : Colors.blueGrey.shade700,
                  ),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Row(
                        children: [
                          Container(
                            padding: const EdgeInsets.symmetric(horizontal: 7, vertical: 2),
                            decoration: BoxDecoration(
                              color: product.metal == 'GOLD' ? Colors.amber.shade100 : Colors.grey.shade200,
                              borderRadius: BorderRadius.circular(6),
                            ),
                            child: Text(
                              product.purity,
                              style: TextStyle(
                                fontSize: 10,
                                fontWeight: FontWeight.bold,
                                color: product.metal == 'GOLD' ? Colors.amber.shade900 : Colors.black87,
                              ),
                            ),
                          ),
                          const Spacer(),
                          if (product.tryonType != null)
                            InkWell(
                              onTap: () => _showTryOnSheet(context, product),
                              borderRadius: BorderRadius.circular(20),
                              child: Container(
                                padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
                                decoration: BoxDecoration(
                                  color: Colors.purple.shade50,
                                  border: Border.all(color: Colors.purple.shade200),
                                  borderRadius: BorderRadius.circular(20),
                                ),
                                child: Row(
                                  mainAxisSize: MainAxisSize.min,
                                  children: [
                                    Icon(Icons.auto_awesome, size: 12, color: Colors.purple.shade700),
                                    const SizedBox(width: 4),
                                    Text(
                                      'AR Try-On',
                                      style: TextStyle(fontSize: 10, fontWeight: FontWeight.bold, color: Colors.purple.shade700),
                                    ),
                                  ],
                                ),
                              ),
                            ),
                        ],
                      ),
                      const SizedBox(height: 6),
                      Text(
                        product.name,
                        style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 15),
                      ),
                      const SizedBox(height: 2),
                      Text(
                        'Net Wt: ${product.netWeightGrams.toStringAsFixed(3)}g | ${product.sku}',
                        style: TextStyle(fontSize: 11, color: Colors.grey.shade600, fontFamily: 'monospace'),
                      ),
                    ],
                  ),
                ),
              ],
            ),
          ),

          // Divider
          Divider(height: 1, color: Colors.grey.withValues(alpha: 0.15)),

          // Dynamic Live Price Bar & Actions
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
            child: Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      children: [
                        Text(
                          '₹${formatCurrencyPaise(price.totalPricePaise)}',
                          style: const TextStyle(fontSize: 18, fontWeight: FontWeight.bold, color: Color(0xFFD4AF37)),
                        ),
                        IconButton(
                          padding: EdgeInsets.zero,
                          constraints: const BoxConstraints(),
                          icon: const Icon(Icons.info_outline, size: 16, color: Colors.grey),
                          tooltip: 'Price Calculation Breakdown',
                          onPressed: () => _showPriceBreakdownSheet(context, product, price),
                        ),
                      ],
                    ),
                    const Text('Live Bullion Price + 3% GST', style: TextStyle(fontSize: 10, color: Colors.grey)),
                  ],
                ),
                Row(
                  children: [
                    OutlinedButton(
                      style: OutlinedButton.styleFrom(
                        padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
                        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(10)),
                      ),
                      onPressed: () => _showPriceBreakdownSheet(context, product, price),
                      child: const Text('Breakdown', style: TextStyle(fontSize: 12)),
                    ),
                    const SizedBox(width: 8),
                    FilledButton(
                      style: FilledButton.styleFrom(
                        backgroundColor: const Color(0xFFD4AF37),
                        foregroundColor: Colors.black,
                        padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
                        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(10)),
                      ),
                      onPressed: () => _showCheckoutSheet(context, ref, product, price),
                      child: const Text('Buy Now', style: TextStyle(fontSize: 12, fontWeight: FontWeight.bold)),
                    ),
                  ],
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }

  // --- AR Try-On Modal Simulation ---
  void _showTryOnSheet(BuildContext context, CatalogItem product) {
    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      backgroundColor: Colors.transparent,
      builder: (ctx) => Container(
        height: MediaQuery.of(ctx).size.height * 0.85,
        decoration: const BoxDecoration(
          color: Color(0xFF121212),
          borderRadius: BorderRadius.vertical(top: Radius.circular(24)),
        ),
        child: Column(
          children: [
            Padding(
              padding: const EdgeInsets.all(16),
              child: Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  Row(
                    children: [
                      const Icon(Icons.auto_awesome, color: Colors.amberAccent, size: 20),
                      const SizedBox(width: 8),
                      Text('AR Virtual Try-On (${product.tryonType})', style: const TextStyle(color: Colors.white, fontWeight: FontWeight.bold, fontSize: 16)),
                    ],
                  ),
                  IconButton(
                    icon: const Icon(Icons.close, color: Colors.white),
                    onPressed: () => Navigator.pop(ctx),
                  ),
                ],
              ),
            ),
            Expanded(
              child: Stack(
                alignment: Alignment.center,
                children: [
                  // Camera simulation backdrop
                  Container(
                    margin: const EdgeInsets.symmetric(horizontal: 16),
                    decoration: BoxDecoration(
                      color: const Color(0xFF1E1E1E),
                      borderRadius: BorderRadius.circular(20),
                      border: Border.all(color: Colors.white12),
                    ),
                    child: Center(
                      child: Column(
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          Icon(Icons.face, size: 100, color: Colors.white.withValues(alpha: 0.2)),
                          const SizedBox(height: 12),
                          const Text('Align face & neck within marker', style: TextStyle(color: Colors.white54, fontSize: 12)),
                        ],
                      ),
                    ),
                  ),
                  // AR Jewellery Overlay Model preview
                  Positioned(
                    bottom: 160,
                    child: Column(
                      children: [
                        Container(
                          padding: const EdgeInsets.all(16),
                          decoration: BoxDecoration(
                            shape: BoxShape.circle,
                            color: Colors.amber.withValues(alpha: 0.15),
                            border: Border.all(color: Colors.amber, width: 2),
                          ),
                          child: Icon(product.icon, size: 60, color: Colors.amberAccent),
                        ),
                        const SizedBox(height: 8),
                        Text(
                          '${product.name} (3D Scaled)',
                          style: const TextStyle(color: Colors.amberAccent, fontSize: 13, fontWeight: FontWeight.bold),
                        ),
                      ],
                    ),
                  ),
                  // AR Controls Overlay
                  Positioned(
                    bottom: 24,
                    left: 24,
                    right: 24,
                    child: Container(
                      padding: const EdgeInsets.all(12),
                      decoration: BoxDecoration(
                        color: Colors.black.withValues(alpha: 0.7),
                        borderRadius: BorderRadius.circular(16),
                      ),
                      child: Row(
                        mainAxisAlignment: MainAxisAlignment.spaceAround,
                        children: [
                          _buildArTool(Icons.camera_alt, 'Capture'),
                          _buildArTool(Icons.brightness_6, 'Lighting'),
                          _buildArTool(Icons.threesixty, 'Rotate 3D'),
                          _buildArTool(Icons.share, 'Share Look'),
                        ],
                      ),
                    ),
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildArTool(IconData icon, String label) {
    return Column(
      mainAxisSize: MainAxisSize.min,
      children: [
        Icon(icon, color: Colors.white, size: 22),
        const SizedBox(height: 4),
        Text(label, style: const TextStyle(color: Colors.white70, fontSize: 10)),
      ],
    );
  }

  // --- Transparent Price Breakdown Sheet ---
  void _showPriceBreakdownSheet(BuildContext context, CatalogItem product, PriceBreakdown price) {
    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      shape: const RoundedRectangleBorder(borderRadius: BorderRadius.vertical(top: Radius.circular(24))),
      builder: (ctx) => Padding(
        padding: const EdgeInsets.all(24),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Expanded(
                  child: Text(
                    product.name,
                    style: const TextStyle(fontSize: 16, fontWeight: FontWeight.bold),
                  ),
                ),
                IconButton(icon: const Icon(Icons.close), onPressed: () => Navigator.pop(ctx)),
              ],
            ),
            const Text(
              'Transparent Jewellery Pricing Formula',
              style: TextStyle(fontSize: 12, color: Colors.grey, fontWeight: FontWeight.w600),
            ),
            const SizedBox(height: 16),
            Container(
              padding: const EdgeInsets.all(12),
              decoration: BoxDecoration(
                color: Colors.amber.shade50,
                borderRadius: BorderRadius.circular(12),
                border: Border.all(color: Colors.amber.shade200),
              ),
              child: const Text(
                'Price = (Net Wt × Today\'s Live Bullion Rate) + Making Charges + Stone Value + 3% Indian GST',
                style: TextStyle(fontSize: 11, color: Color(0xFF634D00), fontWeight: FontWeight.w600),
              ),
            ),
            const SizedBox(height: 16),
            _buildBreakdownRow('Net Metal Weight', '${product.netWeightGrams.toStringAsFixed(3)} grams'),
            _buildBreakdownRow('Live ${product.purity} Rate', '₹${(price.metalRatePaisePerGram / 100).round()}/g'),
            _buildBreakdownRow('Metal Value', '₹${formatCurrencyPaise(price.metalPricePaise)}'),
            _buildBreakdownRow(
              'Making Charges (${product.makingChargeType == 'PERCENTAGE' ? '${product.makingChargeValue}%' : '₹${product.makingChargeValue}'})',
              '₹${formatCurrencyPaise(price.makingChargePaise)}',
            ),
            if (price.stonePricePaise > 0)
              _buildBreakdownRow('Stone / Gemstone Value', '₹${formatCurrencyPaise(price.stonePricePaise)}'),
            _buildBreakdownRow('Subtotal (Before Tax)', '₹${formatCurrencyPaise(price.subtotalPaise)}'),
            _buildBreakdownRow('GST (3% Indian Precious Metals GST)', '₹${formatCurrencyPaise(price.gstPaise)}'),
            const Divider(height: 24),
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                const Text('Total Retail Price', style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
                Text(
                  '₹${formatCurrencyPaise(price.totalPricePaise)}',
                  style: const TextStyle(fontSize: 18, fontWeight: FontWeight.bold, color: Color(0xFFD4AF37)),
                ),
              ],
            ),
            const SizedBox(height: 20),
            SizedBox(
              width: double.infinity,
              child: FilledButton(
                style: FilledButton.styleFrom(
                  backgroundColor: const Color(0xFFD4AF37),
                  foregroundColor: Colors.black,
                  padding: const EdgeInsets.symmetric(vertical: 14),
                  shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
                ),
                onPressed: () => Navigator.pop(ctx),
                child: const Text('Got It', style: TextStyle(fontWeight: FontWeight.bold)),
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildBreakdownRow(String label, String value) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 5),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.spaceBetween,
        children: [
          Text(label, style: const TextStyle(fontSize: 13, color: Colors.grey)),
          Text(value, style: const TextStyle(fontSize: 13, fontWeight: FontWeight.bold, fontFamily: 'monospace')),
        ],
      ),
    );
  }

  // --- Checkout Sheet with "Pay with Savings Scheme" Voucher Deduction ---
  void _showCheckoutSheet(BuildContext context, WidgetRef ref, CatalogItem product, PriceBreakdown price) {
    bool useSavingsScheme = false;
    final pincodeController = TextEditingController(text: '600001');
    final addressController = TextEditingController(text: '12, North Boag Road, T. Nagar, Chennai');
    const voucherAmountPaise = 2500000; // ₹25,000 active matured voucher

    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      shape: const RoundedRectangleBorder(borderRadius: BorderRadius.vertical(top: Radius.circular(24))),
      builder: (ctx) => StatefulBuilder(
        builder: (context, setSheetState) {
          final discountPaise = useSavingsScheme ? voucherAmountPaise : 0;
          final netPayablePaise = price.totalPricePaise > discountPaise ? price.totalPricePaise - discountPaise : 0;

          return Padding(
            padding: EdgeInsets.only(
              left: 24,
              right: 24,
              top: 24,
              bottom: MediaQuery.of(context).viewInsets.bottom + 24,
            ),
            child: SingleChildScrollView(
              child: Column(
                mainAxisSize: MainAxisSize.min,
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: [
                      const Text('Secure Checkout', style: TextStyle(fontSize: 18, fontWeight: FontWeight.bold)),
                      IconButton(icon: const Icon(Icons.close), onPressed: () => Navigator.pop(ctx)),
                    ],
                  ),
                  const SizedBox(height: 12),

                  // Selected Product Mini Card
                  Container(
                    padding: const EdgeInsets.all(12),
                    decoration: BoxDecoration(
                      color: Theme.of(context).cardColor,
                      borderRadius: BorderRadius.circular(12),
                      border: Border.all(color: Colors.grey.withValues(alpha: 0.2)),
                    ),
                    child: Row(
                      children: [
                        Icon(product.icon, size: 28, color: Colors.amber),
                        const SizedBox(width: 10),
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(product.name, style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 13)),
                              Text('Net Wt: ${product.netWeightGrams}g | ${product.purity}', style: const TextStyle(fontSize: 11, color: Colors.grey)),
                            ],
                          ),
                        ),
                        Text('₹${formatCurrencyPaise(price.totalPricePaise)}', style: const TextStyle(fontWeight: FontWeight.bold)),
                      ],
                    ),
                  ),

                  const SizedBox(height: 16),
                  const Text('Delivery Address', style: TextStyle(fontSize: 13, fontWeight: FontWeight.bold)),
                  const SizedBox(height: 6),
                  TextField(
                    controller: addressController,
                    decoration: InputDecoration(
                      labelText: 'Shipping Address',
                      isDense: true,
                      border: OutlineInputBorder(borderRadius: BorderRadius.circular(10)),
                    ),
                  ),
                  const SizedBox(height: 8),
                  Row(
                    children: [
                      Expanded(
                        child: TextField(
                          controller: pincodeController,
                          decoration: InputDecoration(
                            labelText: 'Pincode',
                            isDense: true,
                            border: OutlineInputBorder(borderRadius: BorderRadius.circular(10)),
                          ),
                        ),
                      ),
                      const SizedBox(width: 10),
                      Container(
                        padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 12),
                        decoration: BoxDecoration(
                          color: Colors.green.withValues(alpha: 0.1),
                          borderRadius: BorderRadius.circular(10),
                        ),
                        child: const Row(
                          children: [
                            Icon(Icons.check_circle, size: 14, color: Colors.green),
                            SizedBox(width: 4),
                            Text('Serviceable (2 Days)', style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold, color: Colors.green)),
                          ],
                        ),
                      ),
                    ],
                  ),

                  const SizedBox(height: 16),
                  // Pay with Savings Scheme Feature Card
                  Container(
                    padding: const EdgeInsets.all(12),
                    decoration: BoxDecoration(
                      color: Colors.purple.shade50,
                      borderRadius: BorderRadius.circular(12),
                      border: Border.all(color: Colors.purple.shade200),
                    ),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Row(
                          children: [
                            const Icon(Icons.savings, size: 18, color: Colors.purple),
                            const SizedBox(width: 8),
                            const Expanded(
                              child: Text(
                                'Pay with Savings Scheme Voucher',
                                style: TextStyle(fontSize: 13, fontWeight: FontWeight.bold, color: Colors.purple),
                              ),
                            ),
                            Switch(
                              value: useSavingsScheme,
                              activeThumbColor: Colors.purple,
                              onChanged: (val) {
                                setSheetState(() {
                                  useSavingsScheme = val;
                                });
                              },
                            ),
                          ],
                        ),
                        const SizedBox(height: 4),
                        const Text(
                          'Matured 11-Month Gold Scheme Voucher #VOUCH-MOCK-25K available: ₹25,000 credit',
                          style: TextStyle(fontSize: 11, color: Colors.purple),
                        ),
                      ],
                    ),
                  ),

                  const SizedBox(height: 16),
                  const Divider(),
                  _buildBreakdownRow('Item Gross Value', '₹${formatCurrencyPaise(price.totalPricePaise)}'),
                  if (useSavingsScheme)
                    Padding(
                      padding: const EdgeInsets.symmetric(vertical: 4),
                      child: Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          const Text('Savings Scheme Deduction (VOUCH-MOCK-25K)', style: TextStyle(fontSize: 13, color: Colors.purple, fontWeight: FontWeight.bold)),
                          Text('-₹${formatCurrencyPaise(voucherAmountPaise)}', style: const TextStyle(fontSize: 13, color: Colors.purple, fontWeight: FontWeight.bold, fontFamily: 'monospace')),
                        ],
                      ),
                    ),
                  _buildBreakdownRow('Insured Armoured Courier Transit', 'FREE'),
                  const Divider(),
                  Row(
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: [
                      const Text('Net Amount Payable', style: TextStyle(fontSize: 15, fontWeight: FontWeight.bold)),
                      Text(
                        '₹${formatCurrencyPaise(netPayablePaise)}',
                        style: const TextStyle(fontSize: 18, fontWeight: FontWeight.bold, color: Color(0xFFD4AF37)),
                      ),
                    ],
                  ),

                  const SizedBox(height: 20),
                  SizedBox(
                    width: double.infinity,
                    child: FilledButton(
                      style: FilledButton.styleFrom(
                        backgroundColor: const Color(0xFFD4AF37),
                        foregroundColor: Colors.black,
                        padding: const EdgeInsets.symmetric(vertical: 14),
                        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
                      ),
                      onPressed: () {
                        // Place order
                        final newOrder = CustomerOrder(
                          id: 'ord-${DateTime.now().millisecondsSinceEpoch}',
                          orderNumber: 'AUR-ORD-${DateTime.now().millisecondsSinceEpoch.toString().substring(5)}',
                          createdAt: 'Just now',
                          customerName: 'Sivasarathy V',
                          customerPhone: '9876543210',
                          shippingAddress: addressController.text,
                          shippingCity: 'Chennai',
                          shippingPincode: pincodeController.text,
                          items: [
                            CustomerOrderItem(
                              productId: product.id,
                              productName: product.name,
                              quantity: 1,
                              netWeightGrams: product.netWeightGrams,
                              metalRatePaisePerGram: price.metalRatePaisePerGram,
                              makingChargePaise: price.makingChargePaise,
                              gstPaise: price.gstPaise,
                              totalPricePaise: price.totalPricePaise,
                            )
                          ],
                          grossAmountPaise: price.totalPricePaise,
                          voucherDiscountPaise: useSavingsScheme ? voucherAmountPaise : 0,
                          voucherCode: useSavingsScheme ? 'VOUCH-MOCK-25K' : null,
                          netPayablePaise: netPayablePaise,
                          orderStatus: 'PLACED',
                          courierPartner: 'BVC Secure Armoured Logistics',
                          trackingAwb: 'BVC-CHE-NEW-${(1000 + (DateTime.now().millisecond * 7))}',
                          timeline: [
                            const OrderTimelineMilestone(
                              status: 'PLACED',
                              timestamp: 'Just now',
                              note: 'Order successfully placed. Bullion reserved in vault with live price lock.',
                            )
                          ],
                        );

                        ref.read(customerStoreOrdersProvider.notifier).update((list) => [newOrder, ...list]);
                        Navigator.pop(ctx);

                        // Show order success confirmation
                        showDialog(
                          context: context,
                          builder: (dCtx) => AlertDialog(
                            shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(20)),
                            title: const Row(
                              children: [
                                Icon(Icons.check_circle, color: Colors.green),
                                SizedBox(width: 8),
                                Text('Order Confirmed!', style: TextStyle(fontSize: 16)),
                              ],
                            ),
                            content: Column(
                              mainAxisSize: MainAxisSize.min,
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                Text('Order #${newOrder.orderNumber}', style: const TextStyle(fontWeight: FontWeight.bold)),
                                const SizedBox(height: 6),
                                const Text('Your jewellery order is locked at today\'s bullion rate and assigned to armoured logistics transit.'),
                                const SizedBox(height: 10),
                                if (useSavingsScheme)
                                  const Text('✓ Matured Savings Scheme voucher of ₹25,000 redeemed successfully.', style: TextStyle(color: Colors.purple, fontSize: 12, fontWeight: FontWeight.bold)),
                              ],
                            ),
                            actions: [
                              TextButton(
                                onPressed: () {
                                  Navigator.pop(dCtx);
                                  showCustomerOrdersSheet(context, ref);
                                },
                                child: const Text('Track Order'),
                              ),
                              FilledButton(
                                onPressed: () => Navigator.pop(dCtx),
                                child: const Text('Done'),
                              ),
                            ],
                          ),
                        );
                      },
                      child: const Text('Confirm & Place Order', style: TextStyle(fontWeight: FontWeight.bold, fontSize: 14)),
                    ),
                  ),
                ],
              ),
            ),
          );
        },
      ),
    );
  }
}

// --- Customer Orders & Live Bullion Tracking Sheet ---

void showCustomerOrdersSheet(BuildContext context, WidgetRef ref) {
  showModalBottomSheet(
    context: context,
    isScrollControlled: true,
    shape: const RoundedRectangleBorder(borderRadius: BorderRadius.vertical(top: Radius.circular(24))),
    builder: (ctx) => Consumer(
      builder: (context, ref, _) {
        final orders = ref.watch(customerStoreOrdersProvider);

        return Container(
          height: MediaQuery.of(context).size.height * 0.85,
          padding: const EdgeInsets.all(20),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  const Text('My Jewellery Orders', style: TextStyle(fontSize: 18, fontWeight: FontWeight.bold)),
                  IconButton(icon: const Icon(Icons.close), onPressed: () => Navigator.pop(ctx)),
                ],
              ),
              const Text('Track armed transit checkpoints & delivery timeline', style: TextStyle(fontSize: 12, color: Colors.grey)),
              const SizedBox(height: 16),
              Expanded(
                child: orders.isEmpty
                    ? const Center(child: Text('No orders yet', style: TextStyle(color: Colors.grey)))
                    : ListView.builder(
                        itemCount: orders.length,
                        itemBuilder: (context, index) {
                          final order = orders[index];
                          return _buildOrderTrackingCard(context, order);
                        },
                      ),
              ),
            ],
          ),
        );
      },
    ),
  );
}

Widget _buildOrderTrackingCard(BuildContext context, CustomerOrder order) {
  Color statusColor = Colors.amber;
  if (order.orderStatus == 'CONFIRMED') statusColor = Colors.blue;
  if (order.orderStatus == 'PACKED') statusColor = Colors.indigo;
  if (order.orderStatus == 'SHIPPED') statusColor = Colors.purple;
  if (order.orderStatus == 'DELIVERED') statusColor = Colors.green;

  return Container(
    margin: const EdgeInsets.only(bottom: 16),
    padding: const EdgeInsets.all(16),
    decoration: BoxDecoration(
      color: Theme.of(context).cardColor,
      borderRadius: BorderRadius.circular(16),
      border: Border.all(color: Colors.grey.withValues(alpha: 0.2)),
    ),
    child: Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(order.orderNumber, style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 14)),
                Text(order.createdAt, style: const TextStyle(fontSize: 11, color: Colors.grey)),
              ],
            ),
            Container(
              padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
              decoration: BoxDecoration(
                color: statusColor.withValues(alpha: 0.15),
                borderRadius: BorderRadius.circular(12),
                border: Border.all(color: statusColor),
              ),
              child: Text(
                order.orderStatus,
                style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold, color: statusColor),
              ),
            ),
          ],
        ),
        const SizedBox(height: 12),
        // Item summaries
        for (final item in order.items)
          Padding(
            padding: const EdgeInsets.only(bottom: 4),
            child: Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Text('${item.productName} (x${item.quantity})', style: const TextStyle(fontSize: 12)),
                Text('₹${formatCurrencyPaise(item.totalPricePaise)}', style: const TextStyle(fontSize: 12, fontWeight: FontWeight.bold)),
              ],
            ),
          ),
        if (order.voucherDiscountPaise > 0)
          Padding(
            padding: const EdgeInsets.only(top: 4),
            child: Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Text('Voucher Benefit (${order.voucherCode})', style: const TextStyle(fontSize: 12, color: Colors.purple, fontWeight: FontWeight.bold)),
                Text('-₹${formatCurrencyPaise(order.voucherDiscountPaise)}', style: const TextStyle(fontSize: 12, color: Colors.purple, fontWeight: FontWeight.bold)),
              ],
            ),
          ),
        const SizedBox(height: 8),
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            const Text('Net Paid:', style: TextStyle(fontSize: 12, color: Colors.grey)),
            Text('₹${formatCurrencyPaise(order.netPayablePaise)}', style: const TextStyle(fontSize: 14, fontWeight: FontWeight.bold, color: Color(0xFFD4AF37))),
          ],
        ),
        const Divider(height: 20),

        // Logistics & AWB
        if (order.trackingAwb != null) ...[
          Container(
            padding: const EdgeInsets.all(10),
            decoration: BoxDecoration(
              color: Colors.blue.withValues(alpha: 0.08),
              borderRadius: BorderRadius.circular(10),
            ),
            child: Row(
              children: [
                const Icon(Icons.shield_outlined, size: 16, color: Colors.blue),
                const SizedBox(width: 8),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(order.courierPartner ?? 'Armoured Logistics', style: const TextStyle(fontSize: 11, fontWeight: FontWeight.bold, color: Colors.blue)),
                      Text('AWB: ${order.trackingAwb}', style: const TextStyle(fontSize: 10, fontFamily: 'monospace', color: Colors.blue)),
                    ],
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: 12),
        ],

        // Timeline milestones
        const Text('Logistics Checkpoints:', style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold, color: Colors.grey)),
        const SizedBox(height: 8),
        for (final m in order.timeline)
          Padding(
            padding: const EdgeInsets.only(bottom: 8),
            child: Row(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const Icon(Icons.circle, size: 8, color: Colors.amber),
                const SizedBox(width: 8),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          Text(m.status, style: const TextStyle(fontSize: 11, fontWeight: FontWeight.bold)),
                          Text(m.timestamp, style: const TextStyle(fontSize: 10, color: Colors.grey)),
                        ],
                      ),
                      Text(m.note, style: const TextStyle(fontSize: 11, color: Colors.black87)),
                    ],
                  ),
                ),
              ],
            ),
          ),
      ],
    ),
  );
}
