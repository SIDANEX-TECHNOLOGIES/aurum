package com.aurum.report.service;

import com.aurum.report.api.ReportDtos.*;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central registry of all 32+ operational, financial, and analytical reports in AURUM.
 * Designed per AGENTS.md so that adding report #40 requires only a definition entry.
 */
@Component
public class ReportRegistry {

    private final Map<String, ReportMetadataDto> registry = new ConcurrentHashMap<>();

    public ReportRegistry() {
        registerSchemesReports();
        registerDigiGoldReports();
        registerSalesReports();
        registerInventoryReports();
        registerFinanceReports();
        registerCustomerReports();
    }

    public List<ReportMetadataDto> getAllReports() {
        return new ArrayList<>(registry.values());
    }

    public Optional<ReportMetadataDto> getReport(String code) {
        return Optional.ofNullable(registry.get(code));
    }

    private void register(ReportMetadataDto report) {
        registry.put(report.code(), report);
    }

    private void registerSchemesReports() {
        register(ReportMetadataDto.builder()
                .code("SCHEME_ENROLMENTS")
                .title("1. Scheme-wise Enrolments Report")
                .category(ReportCategory.SCHEMES)
                .description("Active and completed chit enrolments grouped by savings plan.")
                .permissionKey("REPORTS_SCHEMES_VIEW")
                .columns(List.of(
                        new ReportColumn("enrolmentNumber", "Enrolment No", ColumnType.TEXT, 20),
                        new ReportColumn("customerName", "Customer", ColumnType.TEXT, 25),
                        new ReportColumn("planName", "Scheme Plan", ColumnType.TEXT, 20),
                        new ReportColumn("monthlyCommitment", "Monthly Due", ColumnType.CURRENCY_PAISE, 15),
                        new ReportColumn("startDate", "Start Date", ColumnType.DATE, 15),
                        new ReportColumn("status", "Status", ColumnType.STATUS, 12)
                )).build());

        register(ReportMetadataDto.builder()
                .code("CHIT_LEDGER")
                .title("2. Chit Ledger (Per Chit Passbook)")
                .category(ReportCategory.SCHEMES)
                .description("Chronological instalment schedule and gold weight credit entries per chit.")
                .permissionKey("REPORTS_SCHEMES_VIEW")
                .columns(List.of(
                        new ReportColumn("instalmentNo", "Instalment #", ColumnType.NUMBER, 12),
                        new ReportColumn("dueDate", "Due Date", ColumnType.DATE, 15),
                        new ReportColumn("paidDate", "Paid Date", ColumnType.DATE, 15),
                        new ReportColumn("amountPaise", "Amount Paid", ColumnType.CURRENCY_PAISE, 18),
                        new ReportColumn("goldGrams", "Gold Accrued (g)", ColumnType.WEIGHT_GRAMS, 18),
                        new ReportColumn("paymentMode", "Mode", ColumnType.TEXT, 15)
                )).build());

        register(ReportMetadataDto.builder()
                .code("COLLECTION_SUMMARY")
                .title("3. Collection Summary (Daily / Monthly)")
                .category(ReportCategory.SCHEMES)
                .description("Aggregated chit collections by date and collection mode.")
                .permissionKey("REPORTS_SCHEMES_VIEW")
                .columns(List.of(
                        new ReportColumn("date", "Collection Date", ColumnType.DATE, 15),
                        new ReportColumn("totalTransactions", "Transactions", ColumnType.NUMBER, 15),
                        new ReportColumn("counterCash", "Counter Cash", ColumnType.CURRENCY_PAISE, 18),
                        new ReportColumn("digitalUpi", "UPI / Online", ColumnType.CURRENCY_PAISE, 18),
                        new ReportColumn("agentCollections", "Field Agents", ColumnType.CURRENCY_PAISE, 18),
                        new ReportColumn("totalCollection", "Total (₹)", ColumnType.CURRENCY_PAISE, 20)
                )).build());

        register(ReportMetadataDto.builder()
                .code("PENDING_OVERDUE_DUES")
                .title("4. Pending & Overdue Chit Dues")
                .category(ReportCategory.SCHEMES)
                .description("List of customers with upcoming or missed chit instalment dues.")
                .permissionKey("REPORTS_SCHEMES_VIEW")
                .columns(List.of(
                        new ReportColumn("customerName", "Customer", ColumnType.TEXT, 25),
                        new ReportColumn("phone", "Mobile", ColumnType.TEXT, 15),
                        new ReportColumn("enrolmentNumber", "Enrolment #", ColumnType.TEXT, 20),
                        new ReportColumn("dueInstalment", "Missed Instalment", ColumnType.NUMBER, 15),
                        new ReportColumn("overdueAmount", "Overdue Amount", ColumnType.CURRENCY_PAISE, 18),
                        new ReportColumn("dueDate", "Due Since", ColumnType.DATE, 15)
                )).build());

        register(ReportMetadataDto.builder()
                .code("MATURED_UNREDEEMED")
                .title("5. Matured & Unredeemed Enrolments")
                .category(ReportCategory.SCHEMES)
                .description("Chits that reached maturity date but have not yet been redeemed for jewellery.")
                .permissionKey("REPORTS_SCHEMES_VIEW")
                .columns(List.of(
                        new ReportColumn("enrolmentNumber", "Enrolment #", ColumnType.TEXT, 20),
                        new ReportColumn("customerName", "Customer", ColumnType.TEXT, 25),
                        new ReportColumn("maturityDate", "Matured On", ColumnType.DATE, 15),
                        new ReportColumn("totalPaid", "Total Principal", ColumnType.CURRENCY_PAISE, 18),
                        new ReportColumn("goldWeightGrams", "Total Gold (g)", ColumnType.WEIGHT_GRAMS, 18),
                        new ReportColumn("benefitAmount", "Maturity Benefit", ColumnType.CURRENCY_PAISE, 18)
                )).build());

        register(ReportMetadataDto.builder()
                .code("CLOSED_REDEEMED")
                .title("6. Closed & Redeemed Chits Register")
                .category(ReportCategory.SCHEMES)
                .description("Historical register of fully redeemed schemes with invoice references.")
                .permissionKey("REPORTS_SCHEMES_VIEW")
                .columns(List.of(
                        new ReportColumn("enrolmentNumber", "Enrolment #", ColumnType.TEXT, 20),
                        new ReportColumn("customerName", "Customer", ColumnType.TEXT, 25),
                        new ReportColumn("redemptionDate", "Redeemed Date", ColumnType.DATE, 15),
                        new ReportColumn("voucherCode", "Voucher Used", ColumnType.TEXT, 18),
                        new ReportColumn("redeemedAmount", "Voucher Value", ColumnType.CURRENCY_PAISE, 18)
                )).build());

        register(ReportMetadataDto.builder()
                .code("CHIT_DEFAULTERS")
                .title("7. Scheme Defaulters Analysis")
                .category(ReportCategory.SCHEMES)
                .description("Customers with two or more consecutive unpaid monthly instalments.")
                .permissionKey("REPORTS_SCHEMES_VIEW")
                .columns(List.of(
                        new ReportColumn("customerName", "Customer", ColumnType.TEXT, 25),
                        new ReportColumn("phone", "Mobile", ColumnType.TEXT, 15),
                        new ReportColumn("planName", "Scheme", ColumnType.TEXT, 20),
                        new ReportColumn("missedMonths", "Missed Months", ColumnType.NUMBER, 15),
                        new ReportColumn("totalDuePaise", "Total Arrears", ColumnType.CURRENCY_PAISE, 18),
                        new ReportColumn("lastPaidDate", "Last Active Payment", ColumnType.DATE, 18)
                )).build());

        register(ReportMetadataDto.builder()
                .code("SCHEME_LIABILITY")
                .title("8. Scheme Gold & Cash Liability")
                .category(ReportCategory.SCHEMES)
                .description("Current total gold gram and rupee liability across all ongoing scheme contracts.")
                .permissionKey("REPORTS_SCHEMES_VIEW")
                .columns(List.of(
                        new ReportColumn("planName", "Scheme Plan", ColumnType.TEXT, 25),
                        new ReportColumn("activeCount", "Active Chits", ColumnType.NUMBER, 15),
                        new ReportColumn("cashLiability", "Rupee Liability", ColumnType.CURRENCY_PAISE, 20),
                        new ReportColumn("goldWeightLiability", "Gold Grams Liability", ColumnType.WEIGHT_GRAMS, 20),
                        new ReportColumn("bonusLiability", "Promised Bonus", ColumnType.CURRENCY_PAISE, 20)
                )).build());

        register(ReportMetadataDto.builder()
                .code("AGENT_COLLECTIONS")
                .title("9. Agent-wise Field Collections")
                .category(ReportCategory.SCHEMES)
                .description("Doorstep collections, commission entitlement, and branch settlement status.")
                .permissionKey("REPORTS_SCHEMES_VIEW")
                .columns(List.of(
                        new ReportColumn("agentName", "Agent Name", ColumnType.TEXT, 25),
                        new ReportColumn("collectionCount", "Receipts Issued", ColumnType.NUMBER, 15),
                        new ReportColumn("totalCollected", "Collected Amount", ColumnType.CURRENCY_PAISE, 20),
                        new ReportColumn("handedOverAmount", "Settled at Branch", ColumnType.CURRENCY_PAISE, 20),
                        new ReportColumn("unsettledCash", "In-Hand Cash", ColumnType.CURRENCY_PAISE, 20)
                )).build());

        register(ReportMetadataDto.builder()
                .code("BRANCH_COLLECTIONS")
                .title("10. Branch-wise Collection & Enrolment")
                .category(ReportCategory.SCHEMES)
                .description("Comparative breakdown of revenue and enrolments across showroom branches.")
                .permissionKey("REPORTS_SCHEMES_VIEW")
                .columns(List.of(
                        new ReportColumn("branchName", "Branch", ColumnType.TEXT, 25),
                        new ReportColumn("newEnrolments", "New Enrolments", ColumnType.NUMBER, 15),
                        new ReportColumn("schemeCollections", "Chit Collections", ColumnType.CURRENCY_PAISE, 20),
                        new ReportColumn("retailSales", "Showroom Sales", ColumnType.CURRENCY_PAISE, 20),
                        new ReportColumn("totalBranchRevenue", "Total Inflow", ColumnType.CURRENCY_PAISE, 20)
                )).build());

        register(ReportMetadataDto.builder()
                .code("UPCOMING_MATURITIES")
                .title("11. Upcoming Maturities Forecast")
                .category(ReportCategory.SCHEMES)
                .description("Enrolments approaching maturity over the next 30, 60, and 90 days.")
                .permissionKey("REPORTS_SCHEMES_VIEW")
                .columns(List.of(
                        new ReportColumn("maturityMonth", "Maturity Period", ColumnType.TEXT, 20),
                        new ReportColumn("chitsCount", "Total Chits", ColumnType.NUMBER, 15),
                        new ReportColumn("expectedGoldDemand", "Gold Grams Demand", ColumnType.WEIGHT_GRAMS, 20),
                        new ReportColumn("expectedPayoutValue", "Gross Value (₹)", ColumnType.CURRENCY_PAISE, 20)
                )).build());
    }

    private void registerDigiGoldReports() {
        register(ReportMetadataDto.builder()
                .code("DIGI_HOLDINGS")
                .title("12. Customer Digi Gold & Silver Holdings")
                .category(ReportCategory.DIGI_GOLD)
                .description("Customer digital vault gram balances and current market valuation.")
                .permissionKey("REPORTS_DIGI_VIEW")
                .columns(List.of(
                        new ReportColumn("customerName", "Customer", ColumnType.TEXT, 25),
                        new ReportColumn("goldGrams", "Digi Gold (g)", ColumnType.WEIGHT_GRAMS, 18),
                        new ReportColumn("silverGrams", "Digi Silver (g)", ColumnType.WEIGHT_GRAMS, 18),
                        new ReportColumn("marketValuation", "Live Value (₹)", ColumnType.CURRENCY_PAISE, 20),
                        new ReportColumn("lastTransactionDate", "Last Active Tx", ColumnType.DATE, 15)
                )).build());

        register(ReportMetadataDto.builder()
                .code("DIGI_BUY_SELL")
                .title("13. Digi Gold Buy / Sell Summary")
                .category(ReportCategory.DIGI_GOLD)
                .description("Daily and monthly digital bullion accumulation and liquidation trade volume.")
                .permissionKey("REPORTS_DIGI_VIEW")
                .columns(List.of(
                        new ReportColumn("date", "Trade Date", ColumnType.DATE, 15),
                        new ReportColumn("buyGrams", "Buy Volume (g)", ColumnType.WEIGHT_GRAMS, 18),
                        new ReportColumn("buyValuePaise", "Buy Value (₹)", ColumnType.CURRENCY_PAISE, 18),
                        new ReportColumn("sellGrams", "Sell Volume (g)", ColumnType.WEIGHT_GRAMS, 18),
                        new ReportColumn("sellValuePaise", "Sell Value (₹)", ColumnType.CURRENCY_PAISE, 18)
                )).build());

        register(ReportMetadataDto.builder()
                .code("DIGI_SIP_STATUS")
                .title("14. Digi Gold SIP Schedules Status")
                .category(ReportCategory.DIGI_GOLD)
                .description("Active, paused, and completed automated daily/weekly/monthly gold SIPs.")
                .permissionKey("REPORTS_DIGI_VIEW")
                .columns(List.of(
                        new ReportColumn("customerName", "Customer", ColumnType.TEXT, 25),
                        new ReportColumn("frequency", "Frequency", ColumnType.TEXT, 15),
                        new ReportColumn("sipAmount", "Amount Per Cycle", ColumnType.CURRENCY_PAISE, 18),
                        new ReportColumn("cyclesCompleted", "Completed Cycles", ColumnType.NUMBER, 15),
                        new ReportColumn("status", "SIP Status", ColumnType.STATUS, 15)
                )).build());

        register(ReportMetadataDto.builder()
                .code("DIGI_PAYOUT_AGEING")
                .title("15. Digi Gold Payout Queue Ageing")
                .category(ReportCategory.DIGI_GOLD)
                .description("Bank account payout requests for customer digital gold sales and settlement ageing.")
                .permissionKey("REPORTS_DIGI_VIEW")
                .columns(List.of(
                        new ReportColumn("payoutId", "Payout Ref", ColumnType.TEXT, 18),
                        new ReportColumn("customerName", "Customer", ColumnType.TEXT, 25),
                        new ReportColumn("payoutAmount", "Net Payout", ColumnType.CURRENCY_PAISE, 18),
                        new ReportColumn("requestedAt", "Requested At", ColumnType.DATE, 15),
                        new ReportColumn("ageingDays", "Days Pending", ColumnType.NUMBER, 12),
                        new ReportColumn("status", "Status", ColumnType.STATUS, 12)
                )).build());
    }

    private void registerSalesReports() {
        register(ReportMetadataDto.builder()
                .code("SALES_REGISTER")
                .title("16. Detailed Sales Register")
                .category(ReportCategory.SALES)
                .description("Comprehensive chronological register of showroom and POS tax invoices.")
                .permissionKey("REPORTS_SALES_VIEW")
                .columns(List.of(
                        new ReportColumn("invoiceNumber", "Invoice #", ColumnType.TEXT, 20),
                        new ReportColumn("invoiceDate", "Date", ColumnType.DATE, 15),
                        new ReportColumn("customerName", "Customer", ColumnType.TEXT, 25),
                        new ReportColumn("taxableValue", "Taxable (₹)", ColumnType.CURRENCY_PAISE, 18),
                        new ReportColumn("gstAmount", "GST (₹)", ColumnType.CURRENCY_PAISE, 15),
                        new ReportColumn("netAmount", "Net Total (₹)", ColumnType.CURRENCY_PAISE, 18)
                )).build());

        register(ReportMetadataDto.builder()
                .code("CATEGORY_SALES")
                .title("17. Category-wise Jewellery Sales")
                .category(ReportCategory.SALES)
                .description("Revenue and gram weight sold by jewellery product category.")
                .permissionKey("REPORTS_SALES_VIEW")
                .columns(List.of(
                        new ReportColumn("categoryName", "Category", ColumnType.TEXT, 25),
                        new ReportColumn("piecesSold", "Pieces Sold", ColumnType.NUMBER, 15),
                        new ReportColumn("grossWeightGrams", "Gross Wt (g)", ColumnType.WEIGHT_GRAMS, 18),
                        new ReportColumn("netWeightGrams", "Net Wt (g)", ColumnType.WEIGHT_GRAMS, 18),
                        new ReportColumn("totalRevenue", "Revenue (₹)", ColumnType.CURRENCY_PAISE, 20)
                )).build());

        register(ReportMetadataDto.builder()
                .code("STAFF_SALES")
                .title("18. Staff Salesperson Performance")
                .category(ReportCategory.SALES)
                .description("Staff counter billings, target achievement, and total revenue contribution.")
                .permissionKey("REPORTS_SALES_VIEW")
                .columns(List.of(
                        new ReportColumn("staffName", "Staff Member", ColumnType.TEXT, 25),
                        new ReportColumn("invoiceCount", "Bills Generated", ColumnType.NUMBER, 15),
                        new ReportColumn("totalGramsSold", "Grams Sold", ColumnType.WEIGHT_GRAMS, 18),
                        new ReportColumn("totalBillingPaise", "Total Sales (₹)", ColumnType.CURRENCY_PAISE, 20)
                )).build());

        register(ReportMetadataDto.builder()
                .code("OLD_GOLD_EXCHANGE")
                .title("19. Old Gold Exchange & Valuation")
                .category(ReportCategory.SALES)
                .description("Scrap / old gold customer trade-ins, melting loss appraisals, and valuations.")
                .permissionKey("REPORTS_SALES_VIEW")
                .columns(List.of(
                        new ReportColumn("date", "Exchange Date", ColumnType.DATE, 15),
                        new ReportColumn("itemDescription", "Old Jewellery", ColumnType.TEXT, 25),
                        new ReportColumn("grossWeightGrams", "Gross Wt (g)", ColumnType.WEIGHT_GRAMS, 15),
                        new ReportColumn("meltingLossPercent", "Loss %", ColumnType.NUMBER, 12),
                        new ReportColumn("valuationPaise", "Valuation (₹)", ColumnType.CURRENCY_PAISE, 18)
                )).build());

        register(ReportMetadataDto.builder()
                .code("RETURNS_CREDIT_NOTES")
                .title("20. Returns & Credit Notes Register")
                .category(ReportCategory.SALES)
                .description("Customer return authorizations, credit notes issued, and store voucher balances.")
                .permissionKey("REPORTS_SALES_VIEW")
                .columns(List.of(
                        new ReportColumn("creditNoteNumber", "Credit Note #", ColumnType.TEXT, 20),
                        new ReportColumn("date", "Issued Date", ColumnType.DATE, 15),
                        new ReportColumn("originalInvoice", "Original Bill", ColumnType.TEXT, 20),
                        new ReportColumn("reason", "Return Reason", ColumnType.TEXT, 25),
                        new ReportColumn("refundAmount", "Refund (₹)", ColumnType.CURRENCY_PAISE, 18)
                )).build());

        register(ReportMetadataDto.builder()
                .code("GST_SUMMARY")
                .title("21. GST Output Tax Summary (HSN & Rate)")
                .category(ReportCategory.SALES)
                .description("State-wise CGST, SGST, and IGST breakdown for monthly GSTR-1 filing.")
                .permissionKey("REPORTS_SALES_VIEW")
                .columns(List.of(
                        new ReportColumn("hsnCode", "HSN Code", ColumnType.TEXT, 15),
                        new ReportColumn("taxableValue", "Taxable Value (₹)", ColumnType.CURRENCY_PAISE, 20),
                        new ReportColumn("cgstPaise", "CGST 1.5% (₹)", ColumnType.CURRENCY_PAISE, 18),
                        new ReportColumn("sgstPaise", "SGST 1.5% (₹)", ColumnType.CURRENCY_PAISE, 18),
                        new ReportColumn("igstPaise", "IGST 3.0% (₹)", ColumnType.CURRENCY_PAISE, 18),
                        new ReportColumn("totalGstPaise", "Total GST (₹)", ColumnType.CURRENCY_PAISE, 20)
                )).build());

        register(ReportMetadataDto.builder()
                .code("ONLINE_ORDERS")
                .title("22. E-Commerce Online Orders")
                .category(ReportCategory.SALES)
                .description("Omnichannel e-commerce shipments, savings scheme deductions, and net paid.")
                .permissionKey("REPORTS_SALES_VIEW")
                .columns(List.of(
                        new ReportColumn("orderNumber", "Order #", ColumnType.TEXT, 20),
                        new ReportColumn("orderDate", "Date", ColumnType.DATE, 15),
                        new ReportColumn("customerName", "Customer", ColumnType.TEXT, 25),
                        new ReportColumn("grossAmount", "Order Gross", ColumnType.CURRENCY_PAISE, 18),
                        new ReportColumn("voucherDiscount", "Chit Voucher", ColumnType.CURRENCY_PAISE, 18),
                        new ReportColumn("netPaid", "Net Paid (₹)", ColumnType.CURRENCY_PAISE, 18),
                        new ReportColumn("status", "Status", ColumnType.STATUS, 15)
                )).build());

        register(ReportMetadataDto.builder()
                .code("DELIVERY_PERFORMANCE")
                .title("23. Bullion Logistics & Delivery SLA")
                .category(ReportCategory.SALES)
                .description("Armoured logistics dispatch tracking, courier SLA compliance, and delivery TAT.")
                .permissionKey("REPORTS_SALES_VIEW")
                .columns(List.of(
                        new ReportColumn("awbNumber", "AWB Tracking", ColumnType.TEXT, 20),
                        new ReportColumn("courierPartner", "Courier", ColumnType.TEXT, 18),
                        new ReportColumn("dispatchDate", "Dispatched", ColumnType.DATE, 15),
                        new ReportColumn("deliveryDate", "Delivered", ColumnType.DATE, 15),
                        new ReportColumn("transitDays", "Transit Days", ColumnType.NUMBER, 12),
                        new ReportColumn("slaStatus", "SLA Status", ColumnType.STATUS, 15)
                )).build());
    }

    private void registerInventoryReports() {
        register(ReportMetadataDto.builder()
                .code("STOCK_SUMMARY")
                .title("24. Stock Summary by Tag & Category")
                .category(ReportCategory.INVENTORY)
                .description("Showroom physical inventory broken down by metal, purity, and counter location.")
                .permissionKey("REPORTS_INVENTORY_VIEW")
                .columns(List.of(
                        new ReportColumn("metalPurity", "Metal / Purity", ColumnType.TEXT, 20),
                        new ReportColumn("counterLocation", "Showroom Counter", ColumnType.TEXT, 25),
                        new ReportColumn("inStockPieces", "Pieces In-Hand", ColumnType.NUMBER, 15),
                        new ReportColumn("totalGrossWeight", "Gross Wt (g)", ColumnType.WEIGHT_GRAMS, 18),
                        new ReportColumn("totalNetWeight", "Net Wt (g)", ColumnType.WEIGHT_GRAMS, 18)
                )).build());

        register(ReportMetadataDto.builder()
                .code("LOW_STOCK_ALERT")
                .title("25. Low Stock & Reorder Alert")
                .category(ReportCategory.INVENTORY)
                .description("Product lines or gift items where inventory is below minimum safety threshold.")
                .permissionKey("REPORTS_INVENTORY_VIEW")
                .columns(List.of(
                        new ReportColumn("itemName", "Item / Category", ColumnType.TEXT, 25),
                        new ReportColumn("currentStock", "Stock In-Hand", ColumnType.NUMBER, 15),
                        new ReportColumn("minThreshold", "Safety Buffer", ColumnType.NUMBER, 15),
                        new ReportColumn("suggestedReorder", "Reorder Qty", ColumnType.NUMBER, 15)
                )).build());

        register(ReportMetadataDto.builder()
                .code("AGING_STOCK")
                .title("26. Aging Inventory Stock (> 90 Days)")
                .category(ReportCategory.INVENTORY)
                .description("Showcase tagged jewellery pieces unsold for more than 90 days.")
                .permissionKey("REPORTS_INVENTORY_VIEW")
                .columns(List.of(
                        new ReportColumn("tagNo", "Tag #", ColumnType.TEXT, 18),
                        new ReportColumn("huid", "HUID", ColumnType.TEXT, 15),
                        new ReportColumn("metalPurity", "Metal", ColumnType.TEXT, 15),
                        new ReportColumn("netWeightGrams", "Net Wt (g)", ColumnType.WEIGHT_GRAMS, 15),
                        new ReportColumn("daysInStock", "Days in Showcase", ColumnType.NUMBER, 15),
                        new ReportColumn("location", "Counter", ColumnType.TEXT, 20)
                )).build());

        register(ReportMetadataDto.builder()
                .code("GIFT_STOCK_ISSUES")
                .title("27. Promotional Gift Stock & Issues Log")
                .category(ReportCategory.INVENTORY)
                .description("Scheme enrolment reward gift inventory, issues history, and stock balance.")
                .permissionKey("REPORTS_INVENTORY_VIEW")
                .columns(List.of(
                        new ReportColumn("giftItemName", "Gift Item", ColumnType.TEXT, 25),
                        new ReportColumn("totalInwarded", "Inwarded", ColumnType.NUMBER, 15),
                        new ReportColumn("totalIssued", "Issued", ColumnType.NUMBER, 15),
                        new ReportColumn("currentBalance", "Current Stock", ColumnType.NUMBER, 15),
                        new ReportColumn("unitCostPaise", "Unit Cost (₹)", ColumnType.CURRENCY_PAISE, 18)
                )).build());

        register(ReportMetadataDto.builder()
                .code("TAG_PRINT_LOG")
                .title("28. Barbell Tag Print Audit Log")
                .category(ReportCategory.INVENTORY)
                .description("Audit trail of physical jewellery barcode and RFID tag generation events.")
                .permissionKey("REPORTS_INVENTORY_VIEW")
                .columns(List.of(
                        new ReportColumn("tagNo", "Tag #", ColumnType.TEXT, 20),
                        new ReportColumn("huid", "HUID", ColumnType.TEXT, 15),
                        new ReportColumn("printedAt", "Printed At", ColumnType.DATE, 18),
                        new ReportColumn("staffMember", "Operator", ColumnType.TEXT, 20),
                        new ReportColumn("printType", "Format", ColumnType.TEXT, 15)
                )).build());
    }

    private void registerFinanceReports() {
        register(ReportMetadataDto.builder()
                .code("DAY_BOOK")
                .title("29. Accounting Day Book")
                .category(ReportCategory.FINANCE)
                .description("Complete chronological accounting record of all daily journal and cash entries.")
                .permissionKey("REPORTS_FINANCE_VIEW")
                .columns(List.of(
                        new ReportColumn("timestamp", "Time", ColumnType.DATE, 15),
                        new ReportColumn("voucherType", "Entry Type", ColumnType.TEXT, 18),
                        new ReportColumn("accountHead", "Account Head", ColumnType.TEXT, 25),
                        new ReportColumn("debitPaise", "Debit (₹)", ColumnType.CURRENCY_PAISE, 18),
                        new ReportColumn("creditPaise", "Credit (₹)", ColumnType.CURRENCY_PAISE, 18)
                )).build());

        register(ReportMetadataDto.builder()
                .code("CASH_BOOK")
                .title("30. Showroom Cash Book")
                .category(ReportCategory.FINANCE)
                .description("Cash counter collections, petty cash outlays, and end-of-day bank deposits.")
                .permissionKey("REPORTS_FINANCE_VIEW")
                .columns(List.of(
                        new ReportColumn("date", "Date", ColumnType.DATE, 15),
                        new ReportColumn("openingCash", "Opening Cash", ColumnType.CURRENCY_PAISE, 18),
                        new ReportColumn("cashReceipts", "Cash Inflow", ColumnType.CURRENCY_PAISE, 18),
                        new ReportColumn("cashPayments", "Cash Outflow", ColumnType.CURRENCY_PAISE, 18),
                        new ReportColumn("closingCash", "Closing Balance", ColumnType.CURRENCY_PAISE, 18)
                )).build());

        register(ReportMetadataDto.builder()
                .code("TRIAL_BALANCE")
                .title("31. Financial Trial Balance")
                .category(ReportCategory.FINANCE)
                .description("Balanced statement of all debit and credit ledger balances (Debits = Credits).")
                .permissionKey("REPORTS_FINANCE_VIEW")
                .columns(List.of(
                        new ReportColumn("accountGroup", "Account Group", ColumnType.TEXT, 25),
                        new ReportColumn("accountName", "Account Head", ColumnType.TEXT, 25),
                        new ReportColumn("debitTotal", "Debit Balance (₹)", ColumnType.CURRENCY_PAISE, 20),
                        new ReportColumn("creditTotal", "Credit Balance (₹)", ColumnType.CURRENCY_PAISE, 20)
                )).build());

        register(ReportMetadataDto.builder()
                .code("PAYMENT_MODE_SUMMARY")
                .title("32. Payment Mode Settlement Breakdown")
                .category(ReportCategory.FINANCE)
                .description("Collections segmented across UPI, Cash, Credit Card, Bank Transfer, and Chits.")
                .permissionKey("REPORTS_FINANCE_VIEW")
                .columns(List.of(
                        new ReportColumn("mode", "Payment Mode", ColumnType.TEXT, 20),
                        new ReportColumn("transactionCount", "Tx Count", ColumnType.NUMBER, 15),
                        new ReportColumn("volumePaise", "Total Amount (₹)", ColumnType.CURRENCY_PAISE, 20),
                        new ReportColumn("percentageOfTotal", "% Share", ColumnType.NUMBER, 15)
                )).build());

        register(ReportMetadataDto.builder()
                .code("GATEWAY_RECONCILIATION")
                .title("33. Payment Gateway Reconciliation")
                .category(ReportCategory.FINANCE)
                .description("Razorpay / Payment Gateway settlements matched against system receipts.")
                .permissionKey("REPORTS_FINANCE_VIEW")
                .columns(List.of(
                        new ReportColumn("gatewayBatch", "Settlement Batch", ColumnType.TEXT, 20),
                        new ReportColumn("settlementDate", "Settled Date", ColumnType.DATE, 15),
                        new ReportColumn("systemAmount", "System Total", ColumnType.CURRENCY_PAISE, 18),
                        new ReportColumn("gatewayAmount", "Gateway Total", ColumnType.CURRENCY_PAISE, 18),
                        new ReportColumn("discrepancy", "Variance (₹)", ColumnType.CURRENCY_PAISE, 15)
                )).build());

        register(ReportMetadataDto.builder()
                .code("INCENTIVE_STATEMENT")
                .title("34. Staff & Field Agent Incentive Statement")
                .category(ReportCategory.FINANCE)
                .description("Earned sales commissions and collection incentive payouts.")
                .permissionKey("REPORTS_FINANCE_VIEW")
                .columns(List.of(
                        new ReportColumn("personName", "Staff / Agent", ColumnType.TEXT, 25),
                        new ReportColumn("role", "Role", ColumnType.TEXT, 18),
                        new ReportColumn("totalAchieved", "Achieved Volume", ColumnType.CURRENCY_PAISE, 20),
                        new ReportColumn("commissionEarned", "Incentive Earned", ColumnType.CURRENCY_PAISE, 20),
                        new ReportColumn("payoutStatus", "Status", ColumnType.STATUS, 15)
                )).build());

        register(ReportMetadataDto.builder()
                .code("LOYALTY_LIABILITY")
                .title("35. Customer Loyalty Points Liability")
                .category(ReportCategory.FINANCE)
                .description("Outstanding customer reward points balance and equivalent monetary liability.")
                .permissionKey("REPORTS_FINANCE_VIEW")
                .columns(List.of(
                        new ReportColumn("tierName", "Loyalty Tier", ColumnType.TEXT, 20),
                        new ReportColumn("customerCount", "Members", ColumnType.NUMBER, 15),
                        new ReportColumn("totalActivePoints", "Active Points", ColumnType.NUMBER, 18),
                        new ReportColumn("rupeeLiability", "Rupee Liability", ColumnType.CURRENCY_PAISE, 20)
                )).build());
    }

    private void registerCustomerReports() {
        register(ReportMetadataDto.builder()
                .code("CUSTOMER_GROWTH")
                .title("36. Customer Acquisition & Growth")
                .category(ReportCategory.CUSTOMERS)
                .description("Monthly new customer registrations, referral conversion, and KYC verification rate.")
                .permissionKey("REPORTS_CUSTOMERS_VIEW")
                .columns(List.of(
                        new ReportColumn("month", "Month / Year", ColumnType.TEXT, 18),
                        new ReportColumn("newRegistrations", "New Signups", ColumnType.NUMBER, 15),
                        new ReportColumn("kycVerified", "KYC Approved", ColumnType.NUMBER, 15),
                        new ReportColumn("enrolmentConversionPct", "Enrolment Rate %", ColumnType.NUMBER, 18)
                )).build());

        register(ReportMetadataDto.builder()
                .code("TOP_CUSTOMERS")
                .title("37. Top High-Net-Worth Customers (LTV)")
                .category(ReportCategory.CUSTOMERS)
                .description("Top 20 most valuable customers ranked by scheme and retail lifetime spend.")
                .permissionKey("REPORTS_CUSTOMERS_VIEW")
                .columns(List.of(
                        new ReportColumn("rank", "Rank", ColumnType.NUMBER, 10),
                        new ReportColumn("customerName", "Customer", ColumnType.TEXT, 25),
                        new ReportColumn("activeSchemes", "Active Chits", ColumnType.NUMBER, 15),
                        new ReportColumn("totalSpendPaise", "Lifetime Spend", ColumnType.CURRENCY_PAISE, 20),
                        new ReportColumn("loyaltyTier", "Tier", ColumnType.TEXT, 15)
                )).build());

        register(ReportMetadataDto.builder()
                .code("BIRTHDAY_ANNIVERSARY")
                .title("38. Customer Birthdays & Anniversaries")
                .category(ReportCategory.CUSTOMERS)
                .description("Upcoming customer life milestones this month for relationship marketing.")
                .permissionKey("REPORTS_CUSTOMERS_VIEW")
                .columns(List.of(
                        new ReportColumn("customerName", "Customer", ColumnType.TEXT, 25),
                        new ReportColumn("phone", "Mobile", ColumnType.TEXT, 15),
                        new ReportColumn("eventDate", "Event Date", ColumnType.DATE, 15),
                        new ReportColumn("eventType", "Milestone", ColumnType.TEXT, 18),
                        new ReportColumn("specialOfferCode", "Personal Promo", ColumnType.TEXT, 18)
                )).build());

        register(ReportMetadataDto.builder()
                .code("INACTIVE_CUSTOMERS")
                .title("39. Inactive & Churned Customers (> 180 Days)")
                .category(ReportCategory.CUSTOMERS)
                .description("Registered customers with zero scheme payments or store visits in > 180 days.")
                .permissionKey("REPORTS_CUSTOMERS_VIEW")
                .columns(List.of(
                        new ReportColumn("customerName", "Customer", ColumnType.TEXT, 25),
                        new ReportColumn("phone", "Mobile", ColumnType.TEXT, 15),
                        new ReportColumn("lastVisitDate", "Last Active Date", ColumnType.DATE, 18),
                        new ReportColumn("dormantDays", "Days Inactive", ColumnType.NUMBER, 15),
                        new ReportColumn("pastLtvPaise", "Previous Spend", ColumnType.CURRENCY_PAISE, 20)
                )).build());
    }
}
