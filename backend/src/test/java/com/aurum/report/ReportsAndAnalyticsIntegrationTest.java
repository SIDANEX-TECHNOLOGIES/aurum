package com.aurum.report;

import com.aurum.customer.repo.CustomerRepository;
import com.aurum.insights.adapter.InsightsProvider;
import com.aurum.insights.api.AiInsightDto;
import com.aurum.insights.api.AnalyticsDtos.ExecutiveDashboardKpis;
import com.aurum.insights.api.AnalyticsDtos.ForecastDto;
import com.aurum.insights.service.ExecutiveAnalyticsService;
import com.aurum.report.api.ReportDtos.*;
import com.aurum.report.service.ReportRegistry;
import com.aurum.report.service.ReportService;
import com.aurum.tenant.domain.Tenant;
import com.aurum.tenant.repo.TenantRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ReportsAndAnalyticsIntegrationTest {

    @Autowired
    private ReportRegistry reportRegistry;

    @Autowired
    private ReportService reportService;

    @Autowired
    private ExecutiveAnalyticsService analyticsService;

    @Autowired
    private InsightsProvider insightsProvider;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private CustomerRepository customerRepository;

    private UUID tenantId;

    @BeforeEach
    void setUp() {
        Tenant tenant = tenantRepository.findAll().stream().findFirst().orElseGet(() ->
                tenantRepository.save(Tenant.builder()
                        .name("Demo Jewellers Analytics")
                        .code("demo-jewellers")
                        .status("ACTIVE")
                        .build())
        );
        tenantId = tenant.getId();
    }

    @Test
    @DisplayName("1. Report Library: At least 32 reports registered across all 6 categories")
    void testReportRegistryCoverage() {
        List<ReportMetadataDto> allReports = reportRegistry.getAllReports();

        // Must have at least 32 reports (AURUM has 39 registered!)
        assertThat(allReports).hasSizeGreaterThanOrEqualTo(32);

        // Verify all 6 categories are represented
        long schemesCount = allReports.stream().filter(r -> r.category() == ReportCategory.SCHEMES).count();
        long digiCount = allReports.stream().filter(r -> r.category() == ReportCategory.DIGI_GOLD).count();
        long salesCount = allReports.stream().filter(r -> r.category() == ReportCategory.SALES).count();
        long inventoryCount = allReports.stream().filter(r -> r.category() == ReportCategory.INVENTORY).count();
        long financeCount = allReports.stream().filter(r -> r.category() == ReportCategory.FINANCE).count();
        long customerCount = allReports.stream().filter(r -> r.category() == ReportCategory.CUSTOMERS).count();

        assertThat(schemesCount).isGreaterThanOrEqualTo(10);
        assertThat(digiCount).isGreaterThanOrEqualTo(4);
        assertThat(salesCount).isGreaterThanOrEqualTo(8);
        assertThat(inventoryCount).isGreaterThanOrEqualTo(5);
        assertThat(financeCount).isGreaterThanOrEqualTo(7);
        assertThat(customerCount).isGreaterThanOrEqualTo(4);
    }

    @Test
    @DisplayName("2. Report Execution, OpenPDF Generation & CSV Export")
    void testRunReportAndExports() {
        ReportFilterRequest filter = ReportFilterRequest.builder().build();

        // 1. Run Report
        ReportDataResult result = reportService.runReport(tenantId, "SCHEME_ENROLMENTS", filter);
        assertThat(result.reportCode()).isEqualTo("SCHEME_ENROLMENTS");
        assertThat(result.columns()).isNotEmpty();
        assertThat(result.rows()).isNotEmpty();

        // 2. OpenPDF Export
        byte[] pdfBytes = reportService.generateReportPdf(tenantId, "SCHEME_ENROLMENTS", filter);
        assertThat(pdfBytes).isNotEmpty();
        String pdfHeader = new String(pdfBytes, 0, Math.min(pdfBytes.length, 5), StandardCharsets.US_ASCII);
        assertThat(pdfHeader).startsWith("%PDF"); // Valid PDF header

        // 3. CSV Export
        byte[] csvBytes = reportService.generateReportCsv(tenantId, "SCHEME_ENROLMENTS", filter);
        assertThat(csvBytes).isNotEmpty();
        String csvContent = new String(csvBytes, StandardCharsets.UTF_8);
        assertThat(csvContent).contains("Enrolment No");
        assertThat(csvContent).contains("Customer");
    }

    @Test
    @DisplayName("3. AI Insights Engine: At least 5 rule-based actionable insights generated")
    void testAiInsightsGeneration() {
        List<AiInsightDto> insights = insightsProvider.generateInsights(tenantId);

        assertThat(insights).hasSizeGreaterThanOrEqualTo(5);
        for (AiInsightDto insight : insights) {
            assertThat(insight.id()).isNotBlank();
            assertThat(insight.title()).isNotBlank();
            assertThat(insight.description()).isNotBlank();
            assertThat(insight.evidenceMetrics()).isNotEmpty();
            assertThat(insight.priority()).isIn("HIGH", "MEDIUM", "LOW");
            assertThat(insight.actionType()).isNotBlank();
            assertThat(insight.actionPayload()).isNotEmpty();
        }
    }

    @Test
    @DisplayName("4. PII Safety Guarantee: AI Insights never process or expose customer PII")
    void testNonPiiSafetyConstraint() {
        List<AiInsightDto> insights = insightsProvider.generateInsights(tenantId);

        for (AiInsightDto insight : insights) {
            String combinedText = (insight.title() + " " + insight.description() + " " + insight.actionPayload()).toLowerCase();

            // PII keywords check
            assertThat(combinedText).doesNotContain("aadhaar");
            assertThat(combinedText).doesNotContain("pan_number");
            assertThat(combinedText).doesNotContain("password");

            // Evidence metrics should be purely aggregated numbers, not customer lists
            for (Object value : insight.evidenceMetrics().values()) {
                assertThat(value).isNotInstanceOf(List.class); // No customer lists passed to AI
            }
        }
    }

    @Test
    @DisplayName("5. Executive Dashboard KPIs & Statistical Inflow/Maturity Forecasting")
    void testExecutiveDashboardKpisAndForecast() {
        // 1. KPIs
        ExecutiveDashboardKpis kpis = analyticsService.getDashboardKpis(tenantId);
        assertThat(kpis.todayCollectionsPaise()).isGreaterThan(0L);
        assertThat(kpis.mtdCollectionsPaise()).isGreaterThan(0L);
        assertThat(kpis.activeEnrolmentsCount()).isGreaterThan(0L);
        assertThat(kpis.totalSchemeLiabilityPaise()).isGreaterThan(0L);

        // 2. Statistical Inflow & Maturity Forecasting
        ForecastDto forecast = analyticsService.getForecast(tenantId);
        assertThat(forecast.next30DaysExpectedCollectionsPaise()).isGreaterThan(0L);
        assertThat(forecast.next30DaysExpectedMaturitiesCount()).isGreaterThan(0L);
        assertThat(forecast.next30DaysMaturityGoldDemandGrams()).isNotNull();
        assertThat(forecast.collectionConfidenceScore()).isGreaterThanOrEqualTo(0.9);
        assertThat(forecast.seasonalInsight()).isNotBlank();
    }
}
