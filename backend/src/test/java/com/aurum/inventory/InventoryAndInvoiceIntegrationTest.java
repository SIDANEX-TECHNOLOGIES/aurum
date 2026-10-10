package com.aurum.inventory;

import com.aurum.catalog.domain.Category;
import com.aurum.catalog.domain.Product;
import com.aurum.catalog.repo.CategoryRepository;
import com.aurum.catalog.repo.ProductRepository;
import com.aurum.common.context.TenantContext;
import com.aurum.inventory.api.InventoryDtos.*;
import com.aurum.inventory.domain.StockItem;
import com.aurum.inventory.domain.StockMovement;
import com.aurum.inventory.repo.GiftItemRepository;
import com.aurum.inventory.repo.StockItemRepository;
import com.aurum.inventory.repo.StockMovementRepository;
import com.aurum.inventory.service.GiftService;
import com.aurum.inventory.service.InventoryService;
import com.aurum.invoice.api.InvoiceDtos.*;
import com.aurum.invoice.domain.Invoice;
import com.aurum.invoice.repo.InvoiceRepository;
import com.aurum.invoice.service.InvoiceService;
import com.aurum.scheme.domain.RedemptionVoucher;
import com.aurum.scheme.domain.SchemeEnrolment;
import com.aurum.scheme.domain.SchemePlan;
import com.aurum.scheme.repo.RedemptionVoucherRepository;
import com.aurum.scheme.repo.SchemeEnrolmentRepository;
import com.aurum.scheme.repo.SchemePlanRepository;
import com.aurum.tenant.domain.Tenant;
import com.aurum.tenant.repo.TenantRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
public class InventoryAndInvoiceIntegrationTest {

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private GiftService giftService;

    @Autowired
    private InvoiceService invoiceService;

    @Autowired
    private StockItemRepository stockItemRepository;

    @Autowired
    private StockMovementRepository stockMovementRepository;

    @Autowired
    private GiftItemRepository giftItemRepository;

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private SchemePlanRepository schemePlanRepository;

    @Autowired
    private SchemeEnrolmentRepository enrolmentRepository;

    @Autowired
    private RedemptionVoucherRepository voucherRepository;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private com.aurum.customer.repo.CustomerRepository customerRepository;

    private UUID tenantId;
    private Product product;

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

        Category category = categoryRepository.findByTenantIdAndSlug(tenantId, "bangles")
                .orElseGet(() -> categoryRepository.save(Category.builder()
                        .tenantId(tenantId)
                        .name("Bangles")
                        .slug("bangles")
                        .displayOrder(2)
                        .build()));

        product = productRepository.findByTenantIdAndSku(tenantId, "SKU-BANG-002")
                .orElseGet(() -> productRepository.save(Product.builder()
                        .tenantId(tenantId)
                        .category(category)
                        .name("Peacock Bridal Bangles")
                        .slug("peacock-bridal-bangles")
                        .sku("SKU-BANG-002")
                        .metal("GOLD")
                        .purity("22K")
                        .grossWeightGrams(new BigDecimal("32.000"))
                        .netWeightGrams(new BigDecimal("32.000"))
                        .stoneWeightGrams(BigDecimal.ZERO)
                        .makingChargeType("PERCENTAGE")
                        .makingChargeValue(new BigDecimal("10.50"))
                        .stonePricePaise(0L)
                        .stockQuantity(10)
                        .build()));
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    @DisplayName("1. Physical Inventory & Tag Scanner: Create tagged item with HUID, scan and check movements")
    void testStockItemCreationAndScan() {
        String tagNo = "TAG-TEST-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String huid = "HU" + UUID.randomUUID().toString().substring(0, 4).toUpperCase();

        StockItemDto created = inventoryService.createStockItem(
                tenantId,
                CreateStockItemRequest.builder()
                        .productId(product.getId())
                        .tagNo(tagNo)
                        .huid(huid)
                        .metal("GOLD")
                        .purity("22K")
                        .grossWeightGrams(new BigDecimal("32.000"))
                        .netWeightGrams(new BigDecimal("32.000"))
                        .makingChargeType("PERCENTAGE")
                        .makingChargeValue(new BigDecimal("10.50"))
                        .costPricePaise(21000000L) // ₹2,10,000 cost
                        .locationCounter("COUNTER_2")
                        .build(),
                null
        );

        assertThat(created.id()).isNotNull();
        assertThat(created.tagNo()).isEqualTo(tagNo);
        assertThat(created.status()).isEqualTo("IN_STOCK");

        // Scan by Tag No
        StockItemDto scannedByTag = inventoryService.getStockItemByTag(tenantId, tagNo);
        assertThat(scannedByTag.id()).isEqualTo(created.id());

        // Scan by HUID
        StockItemDto scannedByHuid = inventoryService.getStockItemByTag(tenantId, huid);
        assertThat(scannedByHuid.id()).isEqualTo(created.id());

        // Verify append-only movements log has PURCHASE_INWARD
        List<StockMovementDto> movements = inventoryService.getStockMovements(tenantId, created.id());
        assertThat(movements).hasSize(1);
        assertThat(movements.get(0).movementType()).isEqualTo("PURCHASE_INWARD");

        // Verify Barcode Tag OpenPDF generation
        byte[] tagPdf = inventoryService.generateTagBarcodePdf(tenantId, List.of(created.id()));
        assertThat(tagPdf).isNotEmpty();
        assertThat(new String(tagPdf, 0, 4)).isEqualTo("%PDF");
    }

    @Test
    @DisplayName("2. Gift Inventory: Stock tracking, gift issue flow and acknowledgement receipt PDF")
    void testGiftStockAndIssueFlow() {
        String giftCode = "GIFT-SILV-" + UUID.randomUUID().toString().substring(0, 5).toUpperCase();
        GiftItemDto gift = giftService.createGiftItem(
                tenantId,
                CreateGiftItemRequest.builder()
                        .giftCode(giftCode)
                        .name("5g Pure Silver Coin")
                        .costPaise(50000L)
                        .stockQuantity(15)
                        .reorderLevel(3)
                        .description("Chit maturity welcome gift")
                        .build()
        );

        assertThat(gift.stockQuantity()).isEqualTo(15);
        assertThat(gift.isLowStock()).isFalse();

        // Issue 2 coins to customer
        GiftIssueDto issue = giftService.issueGift(
                tenantId,
                IssueGiftRequest.builder()
                        .giftItemId(gift.id())
                        .recipientName("Lakshmi Sundaram")
                        .recipientPhone("9840123456")
                        .reason("SCHEME_MATURITY")
                        .quantity(2)
                        .notes("Matured 11M Swarna Chit Account")
                        .build(),
                null
        );

        assertThat(issue.receiptNo()).isNotNull();
        assertThat(issue.quantity()).isEqualTo(2);

        // Verify stock decremented to 13
        GiftItemDto updatedGift = giftService.listGiftItems(tenantId).stream()
                .filter(g -> g.id().equals(gift.id()))
                .findFirst()
                .orElseThrow();
        assertThat(updatedGift.stockQuantity()).isEqualTo(13);

        // Generate Gift Issue Receipt PDF
        byte[] receiptPdf = giftService.generateGiftReceiptPdf(tenantId, issue.id());
        assertThat(receiptPdf).isNotEmpty();
        assertThat(new String(receiptPdf, 0, 4)).isEqualTo("%PDF");
    }

    @Test
    @DisplayName("3. GST Tax Invoice (Intra-State): CGST 1.5% + SGST 1.5%, stock auto-deduction, and OpenPDF")
    void testIntraStateGstInvoiceGeneration() {
        String tagNo = "TAG-INTRA-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        StockItemDto stock = inventoryService.createStockItem(
                tenantId,
                CreateStockItemRequest.builder()
                        .productId(product.getId())
                        .tagNo(tagNo)
                        .huid("HUID77")
                        .metal("GOLD")
                        .purity("22K")
                        .grossWeightGrams(new BigDecimal("32.000"))
                        .netWeightGrams(new BigDecimal("32.000"))
                        .build(),
                null
        );

        // Create Intra-State Invoice (Buyer state '33' == Seller state '33')
        InvoiceDto invoice = invoiceService.createInvoice(
                tenantId,
                CreateInvoiceRequest.builder()
                        .customerName("Rajesh Kumar")
                        .customerPhone("9876500001")
                        .customerAddress("14, North Usman Road, T. Nagar, Chennai")
                        .customerStateCode("33") // Tamil Nadu
                        .items(List.of(
                                CreateInvoiceItemRequest.builder()
                                        .stockItemId(stock.id())
                                        .tagNo(tagNo)
                                        .itemDescription("Peacock Bridal Bangles (Pair)")
                                        .hsnCode("7113")
                                        .metal("GOLD")
                                        .purity("22K")
                                        .grossWeightGrams(new BigDecimal("32.000"))
                                        .netWeightGrams(new BigDecimal("32.000"))
                                        .ratePaisePerGram(715000L) // ₹7,150/g -> Metal: ₹2,28,800
                                        .makingChargePaise(2402400L) // Making: ₹24,024
                                        .stonePricePaise(0L)
                                        .build()
                        ))
                        .payments(List.of(
                                CreateInvoicePaymentRequest.builder()
                                        .paymentMode("UPI")
                                        .amountPaise(26040672L)
                                        .transactionReference("UPI-HDFC-99182")
                                        .build()
                        ))
                        .build(),
                null
        );

        assertThat(invoice.invoiceNumber()).startsWith("INV-");
        assertThat(invoice.isInterstate()).isFalse();
        assertThat(invoice.cgstRatePercent()).isEqualByComparingTo("1.50");
        assertThat(invoice.sgstRatePercent()).isEqualByComparingTo("1.50");
        assertThat(invoice.igstRatePercent()).isEqualByComparingTo("0.00");
        assertThat(invoice.cgstPaise()).isGreaterThan(0L);
        assertThat(invoice.sgstPaise()).isGreaterThan(0L);
        assertThat(invoice.igstPaise()).isEqualTo(0L);
        assertThat(invoice.totalGstPaise()).isEqualTo(invoice.cgstPaise() + invoice.sgstPaise());

        // Verify stock item was marked as SOLD
        StockItem updatedStock = stockItemRepository.findById(stock.id()).orElseThrow();
        assertThat(updatedStock.getStatus()).isEqualTo("SOLD");

        // Verify append-only stock movement recorded SALE_OUTWARD
        List<StockMovementDto> movements = inventoryService.getStockMovements(tenantId, stock.id());
        assertThat(movements).extracting(StockMovementDto::movementType).contains("SALE_OUTWARD");

        // Download GST Tax Invoice PDF
        byte[] invoicePdf = invoiceService.generateInvoicePdf(tenantId, invoice.id());
        assertThat(invoicePdf).isNotEmpty();
        assertThat(new String(invoicePdf, 0, 4)).isEqualTo("%PDF");
    }

    @Test
    @DisplayName("4. GST Tax Invoice (Inter-State): IGST 3.0%, Old Gold Trade-in, Scheme Voucher & Credit Note")
    void testInterStateInvoiceWithOldGoldAndCreditNote() {
        // Buyer from Bangalore (State code '29') vs Seller in Chennai ('33')
        String tagNo = "TAG-INTER-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        StockItemDto stock = inventoryService.createStockItem(
                tenantId,
                CreateStockItemRequest.builder()
                        .productId(product.getId())
                        .tagNo(tagNo)
                        .huid("HUID55")
                        .metal("GOLD")
                        .purity("22K")
                        .grossWeightGrams(new BigDecimal("10.000"))
                        .netWeightGrams(new BigDecimal("10.000"))
                        .build(),
                null
        );

        // Create Scheme Enrolment and Voucher
        SchemePlan plan = schemePlanRepository.findByTenantId(tenantId).stream().findFirst().orElseGet(() ->
                schemePlanRepository.save(SchemePlan.builder()
                        .tenantId(tenantId)
                        .name("Gold Saver")
                        .code("GS-" + UUID.randomUUID().toString().substring(0, 5))
                        .planType("AMOUNT_FIXED")
                        .durationMonths(11)
                        .active(true)
                        .build())
        );

        var customer = customerRepository.save(com.aurum.customer.domain.Customer.builder()
                .tenantId(tenantId)
                .name("Ananya Hegde")
                .phone("98801" + (10000 + (int)(Math.random() * 89999)))
                .customerCode("CUST-" + UUID.randomUUID().toString().substring(0, 6))
                .referralCode("REF-" + UUID.randomUUID().toString().substring(0, 6))
                .city("Bengaluru")
                .state("Karnataka")
                .build());
        UUID customerId = customer.getId();
        SchemeEnrolment enr = enrolmentRepository.save(SchemeEnrolment.builder()
                .tenantId(tenantId)
                .schemePlanId(plan.getId())
                .customerId(customerId)
                .enrolmentNumber("ENR-GST-" + UUID.randomUUID().toString().substring(0, 5))
                .startDate(LocalDate.now().minusMonths(11))
                .maturityDate(LocalDate.now())
                .monthlyCommitmentPaise(500000L)
                .status("COMPLETED")
                .build());

        String voucherCode = "VOUCH-GST-" + UUID.randomUUID().toString().substring(0, 8);
        RedemptionVoucher voucher = voucherRepository.save(RedemptionVoucher.builder()
                .tenantId(tenantId)
                .customerId(customerId)
                .enrolmentId(enr.getId())
                .voucherCode(voucherCode)
                .benefitType("VOUCHER")
                .voucherAmountPaise(2000000L) // ₹20,000 scheme voucher
                .status("ACTIVE")
                .expiryDate(LocalDate.now().plusDays(60))
                .qrVerificationToken(UUID.randomUUID().toString())
                .build());

        InvoiceDto invoice = invoiceService.createInvoice(
                tenantId,
                CreateInvoiceRequest.builder()
                        .customerId(customerId)
                        .customerName("Ananya Hegde")
                        .customerPhone("9880112233")
                        .customerAddress("88, Indiranagar 100ft Road, Bengaluru")
                        .customerStateCode("29") // Karnataka (Inter-state!)
                        .items(List.of(
                                CreateInvoiceItemRequest.builder()
                                        .stockItemId(stock.id())
                                        .tagNo(tagNo)
                                        .itemDescription("Bridal Gold Jewellery")
                                        .hsnCode("7113")
                                        .metal("GOLD")
                                        .purity("22K")
                                        .grossWeightGrams(new BigDecimal("10.000"))
                                        .netWeightGrams(new BigDecimal("10.000"))
                                        .ratePaisePerGram(715000L) // ₹71,500
                                        .makingChargePaise(858000L) // ₹8,580
                                        .build()
                        ))
                        .oldGoldItems(List.of(
                                CreateOldGoldExchangeRequest.builder()
                                        .itemDescription("Old 22K Gold Chain (Broken)")
                                        .grossWeightGrams(new BigDecimal("5.000"))
                                        .purityAssessed("22K")
                                        .meltingLossPercent(new BigDecimal("2.00")) // 4.900g net pure
                                        .buyRatePaisePerGram(680000L) // Valuation ~ ₹33,320
                                        .remarks("Old gold melting exchange test")
                                        .build()
                        ))
                        .redemptionVoucherCode(voucherCode)
                        .build(),
                null
        );

        // Verify IGST applied (3%) and CGST/SGST are 0
        assertThat(invoice.isInterstate()).isTrue();
        assertThat(invoice.cgstPaise()).isEqualTo(0L);
        assertThat(invoice.sgstPaise()).isEqualTo(0L);
        assertThat(invoice.igstPaise()).isGreaterThan(0L);
        assertThat(invoice.totalGstPaise()).isEqualTo(invoice.igstPaise());

        // Verify Old Gold and Scheme Voucher deductions
        assertThat(invoice.oldGoldExchangeValuePaise()).isGreaterThan(0L);
        assertThat(invoice.schemeVoucherRedemptionPaise()).isEqualTo(2000000L);

        // Verify voucher is marked as CONSUMED
        RedemptionVoucher consumedVoucher = voucherRepository.findById(voucher.getId()).orElseThrow();
        assertThat(consumedVoucher.getStatus()).isEqualTo("CONSUMED");

        // Issue Credit Note for invoice
        CreditNoteDto creditNote = invoiceService.createCreditNote(
                tenantId,
                invoice.id(),
                CreateCreditNoteRequest.builder()
                        .reason("CUSTOMER_RETURN")
                        .refundAmountPaise(invoice.netInvoiceAmountPaise())
                        .refundMode("STORE_CREDIT_VOUCHER")
                        .notes("Customer returned item within 48h")
                        .build(),
                null
        );

        assertThat(creditNote.creditNoteNumber()).startsWith("CRN-");
        assertThat(creditNote.status()).isEqualTo("ISSUED");
    }

    @Test
    @DisplayName("5. Rule 7 Immutability: PostgreSQL trigger prevents UPDATE or DELETE on stock_movements")
    void testStockMovementLedgerImmutability() {
        StockItem stockItem = stockItemRepository.findAll().stream().findFirst().orElseGet(() ->
                stockItemRepository.save(StockItem.builder()
                        .tenantId(tenantId)
                        .tagNo("TAG-IMMUTABLE-" + UUID.randomUUID().toString().substring(0, 5))
                        .metal("GOLD")
                        .purity("22K")
                        .grossWeightGrams(new BigDecimal("15.000"))
                        .netWeightGrams(new BigDecimal("15.000"))
                        .build())
        );

        StockMovement movement = stockMovementRepository.save(StockMovement.builder()
                .tenantId(tenantId)
                .stockItemId(stockItem.getId())
                .movementType("PURCHASE_INWARD")
                .netWeightGrams(new BigDecimal("15.000"))
                .quantity(1)
                .remarks("Ledger immutability test")
                .build());

        // Attempting to modify stock_movements should fail via trigger
        movement.setRemarks("Hacked remarks modification");

        assertThatThrownBy(() -> stockMovementRepository.saveAndFlush(movement))
                .isInstanceOf(Exception.class)
                .hasMessageContaining("Modifications (UPDATE or DELETE) to append-only stock_movements are strictly prohibited");
    }
}
