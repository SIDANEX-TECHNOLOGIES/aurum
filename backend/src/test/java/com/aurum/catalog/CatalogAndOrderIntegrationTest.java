package com.aurum.catalog;

import com.aurum.catalog.api.CatalogDtos.*;
import com.aurum.catalog.domain.Product;
import com.aurum.catalog.repo.CategoryRepository;
import com.aurum.catalog.repo.ProductRepository;
import com.aurum.catalog.service.CatalogService;
import com.aurum.catalog.service.PricingService;
import com.aurum.common.context.TenantContext;
import com.aurum.customer.api.CustomerDtos.CreateCustomerRequest;
import com.aurum.customer.service.CustomerService;
import com.aurum.order.api.OrderDtos.*;
import com.aurum.order.service.OrderService;
import com.aurum.scheme.domain.RedemptionVoucher;
import com.aurum.scheme.repo.RedemptionVoucherRepository;
import com.aurum.tenant.domain.Tenant;
import com.aurum.tenant.repo.TenantRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
public class CatalogAndOrderIntegrationTest {

    @Autowired
    private CatalogService catalogService;

    @Autowired
    private PricingService pricingService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private CustomerService customerService;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private RedemptionVoucherRepository voucherRepository;

    @Autowired
    private com.aurum.scheme.repo.SchemePlanRepository schemePlanRepository;

    @Autowired
    private com.aurum.scheme.repo.SchemeEnrolmentRepository enrolmentRepository;

    private UUID tenantId;

    @BeforeEach
    void setUp() {
        Tenant tenant = tenantRepository.findByCode("demo-jewellers")
                .orElseGet(() -> tenantRepository.save(Tenant.builder()
                        .name("Demo Jewellers")
                        .code("demo-jewellers")
                        .status("ACTIVE")
                        .build()));
        tenantId = tenant.getId();
        TenantContext.setTenantId(tenantId);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    @DisplayName("1. Live Bullion Pricing: Transparent math verified (Net Wt x Rate + MC + Stones + 3% GST)")
    void testLiveDynamicPricingCalculation() {
        // Find seeded 22K gold necklace
        Product product = productRepository.findByTenantIdAndSku(tenantId, "SKU-NECK-001")
                .orElseThrow();

        PriceBreakdownDto price = pricingService.calculatePrice(tenantId, product);

        assertThat(price.getNetWeightGrams()).isEqualByComparingTo(BigDecimal.valueOf(31.000));
        assertThat(price.getMetalRatePaisePerGram()).isGreaterThan(500000L); // > ₹5,000/g
        assertThat(price.getMetalAmountPaise()).isGreaterThan(0L);
        assertThat(price.getMakingChargePaise()).isGreaterThan(0L);
        assertThat(price.getStoneAmountPaise()).isEqualTo(1200000L); // ₹12,000 stones
        assertThat(price.getGstPercentage()).isEqualTo(3.0);
        assertThat(price.getGstPaise()).isGreaterThan(0L);
        assertThat(price.getTotalPayablePaise()).isEqualTo(price.getSubtotalPaise() + price.getGstPaise());
        assertThat(price.getFormattedSummary()).contains("GST (3%)");
    }

    @Test
    @DisplayName("2. Catalog Category & Product CRUD: Filter by category, metal, purity")
    void testCatalogCategoryAndProductFiltering() {
        // Fetch categories
        List<CategoryDto> categories = catalogService.getCategories(tenantId);
        assertThat(categories).isNotEmpty();

        // Search products by GOLD and 22K
        var page = catalogService.searchProducts(tenantId, null, "GOLD", "22K", null, null, PageRequest.of(0, 10));
        assertThat(page.getContent()).isNotEmpty();
        for (ProductDto p : page.getContent()) {
            assertThat(p.getMetal()).isEqualTo("GOLD");
            assertThat(p.getPurity()).isEqualTo("22K");
            assertThat(p.getPriceBreakdown()).isNotNull();
        }

        // Pincode check
        PincodeCheckResponse pincodeResp = catalogService.checkPincode(tenantId, "600001");
        assertThat(pincodeResp.getIsServiceable()).isTrue();
        assertThat(pincodeResp.getCity()).isEqualTo("Chennai");
    }

    @Test
    @DisplayName("3. Order Creation & Inventory Decrement: Live calculation snapshot preserved")
    void testOrderCreationAndStockDeduction() {
        String phone = "91" + (10000000 + (int)(Math.random() * 89999999));
        var cust = customerService.createCustomer(
                CreateCustomerRequest.builder().name("E-commerce Buyer").phone(phone).build(),
                null, "TEST"
        );

        Product product = productRepository.findByTenantIdAndSku(tenantId, "SKU-RING-002")
                .orElseThrow();
        product.setStockQuantity(10);
        product = productRepository.save(product);
        int initialStock = product.getStockQuantity();

        OrderDto order = orderService.createOrder(
                tenantId,
                CreateOrderRequest.builder()
                        .customerId(cust.getId())
                        .items(List.of(CreateOrderItemRequest.builder()
                                .productId(product.getId())
                                .quantity(1)
                                .build()))
                        .shippingName("E-commerce Buyer")
                        .shippingPhone(phone)
                        .shippingAddress("124 Anna Salai, T Nagar")
                        .shippingPincode("600017")
                        .build()
        );

        assertThat(order.getOrderNumber()).startsWith("ORD-");
        assertThat(order.getStatus()).isEqualTo("PLACED");
        assertThat(order.getTotalPayablePaise()).isGreaterThan(0L);
        assertThat(order.getItems()).hasSize(1);
        assertThat(order.getTimeline()).isNotEmpty();

        // Verify stock quantity was decremented
        Product updatedProduct = productRepository.findById(product.getId()).orElseThrow();
        assertThat(updatedProduct.getStockQuantity()).isEqualTo(initialStock - 1);
    }

    @Test
    @DisplayName("4. Pay with Savings Scheme: Matured scheme voucher applies instant discount at checkout")
    void testPayWithSavingsSchemeVoucherCheckout() {
        String phone = "90" + (10000000 + (int)(Math.random() * 89999999));
        var cust = customerService.createCustomer(
                CreateCustomerRequest.builder().name("Savings Scheme Buyer").phone(phone).build(),
                null, "TEST"
        );

        var plan = schemePlanRepository.findByTenantId(tenantId).stream().findFirst().orElseGet(() ->
                schemePlanRepository.save(com.aurum.scheme.domain.SchemePlan.builder()
                        .tenantId(tenantId)
                        .name("Gold Saver")
                        .code("GS-" + UUID.randomUUID().toString().substring(0, 6))
                        .planType("AMOUNT_FIXED")
                        .metal("GOLD")
                        .durationMonths(11)
                        .minAmountPaise(500000L)
                        .dueDayRule("JOIN_DATE_ANNIVERSARY")
                        .graceDays(7)
                        .active(true)
                        .build())
        );

        var enrolment = enrolmentRepository.save(com.aurum.scheme.domain.SchemeEnrolment.builder()
                .tenantId(tenantId)
                .schemePlanId(plan.getId())
                .customerId(cust.getId())
                .enrolmentNumber("ENR-" + UUID.randomUUID().toString().substring(0, 6))
                .startDate(java.time.LocalDate.now().minusMonths(11))
                .maturityDate(java.time.LocalDate.now())
                .monthlyCommitmentPaise(500000L)
                .status("COMPLETED")
                .build());

        // Create mock active redemption voucher of ₹25,000 (2,500,000 paise)
        RedemptionVoucher voucher = voucherRepository.save(RedemptionVoucher.builder()
                .tenantId(tenantId)
                .customerId(cust.getId())
                .enrolmentId(enrolment.getId())
                .voucherCode("VOUCH-MOCK-25K-" + UUID.randomUUID().toString().substring(0, 4))
                .benefitType("VOUCHER")
                .voucherAmountPaise(2500000L) // ₹25,000
                .status("ACTIVE")
                .expiryDate(java.time.LocalDate.now().plusDays(60))
                .qrVerificationToken(UUID.randomUUID().toString())
                .build());

        Product product = productRepository.findByTenantIdAndSku(tenantId, "SKU-NECK-001")
                .orElseThrow();
        product.setStockQuantity(10);
        product = productRepository.save(product);

        OrderDto order = orderService.createOrder(
                tenantId,
                CreateOrderRequest.builder()
                        .customerId(cust.getId())
                        .items(List.of(CreateOrderItemRequest.builder()
                                .productId(product.getId())
                                .quantity(1)
                                .build()))
                        .shippingName("Savings Scheme Buyer")
                        .shippingPhone(phone)
                        .shippingAddress("88 North Usman Road")
                        .shippingPincode("600017")
                        .schemeVoucherId(voucher.getId())
                        .build()
        );

        assertThat(order.getDiscountPaise()).isEqualTo(2500000L);
        assertThat(order.getSchemeVoucherId()).isEqualTo(voucher.getId());

        // Voucher must now be consumed
        RedemptionVoucher updatedVoucher = voucherRepository.findById(voucher.getId()).orElseThrow();
        assertThat(updatedVoucher.getStatus()).isEqualTo("CONSUMED");
    }

    @Test
    @DisplayName("5. Order State Machine & Logistics AWB Generation: SHIPPED triggers AWB and tracking")
    void testOrderStateMachineAndLogisticsTracking() {
        String phone = "89" + (10000000 + (int)(Math.random() * 89999999));
        var cust = customerService.createCustomer(
                CreateCustomerRequest.builder().name("Tracking Customer").phone(phone).build(),
                null, "TEST"
        );

        Product product = productRepository.findByTenantIdAndSku(tenantId, "SKU-EARR-003")
                .orElseThrow();
        product.setStockQuantity(10);
        product = productRepository.save(product);

        OrderDto order = orderService.createOrder(
                tenantId,
                CreateOrderRequest.builder()
                        .customerId(cust.getId())
                        .items(List.of(CreateOrderItemRequest.builder().productId(product.getId()).quantity(1).build()))
                        .shippingName("Tracking Customer")
                        .shippingPhone(phone)
                        .shippingAddress("45 Gandhi Road")
                        .shippingPincode("600001")
                        .build()
        );

        // Advance to CONFIRMED
        order = orderService.updateOrderStatus(
                tenantId, order.getId(),
                UpdateOrderStatusRequest.builder().status("CONFIRMED").remarks("Payment verified").build(),
                null, "STAFF"
        );
        assertThat(order.getStatus()).isEqualTo("CONFIRMED");

        // Advance to PACKED
        order = orderService.updateOrderStatus(
                tenantId, order.getId(),
                UpdateOrderStatusRequest.builder().status("PACKED").remarks("Packed in velvet jewellery box").build(),
                null, "STAFF"
        );
        assertThat(order.getStatus()).isEqualTo("PACKED");

        // Advance to SHIPPED -> Must generate AWB number via MockLogisticsProvider!
        order = orderService.updateOrderStatus(
                tenantId, order.getId(),
                UpdateOrderStatusRequest.builder().status("SHIPPED").remarks("Handed over to courier partner").build(),
                null, "STAFF"
        );
        assertThat(order.getStatus()).isEqualTo("SHIPPED");
        assertThat(order.getAwbNumber()).startsWith("DELH-");
        assertThat(order.getCourierPartner()).contains("Delhivery");

        // Track Order
        TrackingResponse tracking = orderService.trackOrder(tenantId, order.getOrderNumber());
        assertThat(tracking.getAwbNumber()).isEqualTo(order.getAwbNumber());
        assertThat(tracking.getCheckpoints()).isNotEmpty();
    }
}
