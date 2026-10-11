package com.aurum.common.monitoring;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class AurumMetricsService {

    private final MeterRegistry registry;

    public AurumMetricsService(MeterRegistry registry) {
        this.registry = registry;
    }

    public void recordPayment(String tenantId, String status, String gateway, long amountPaise) {
        Counter.builder("aurum.payments.total")
                .description("Total number of payment transactions processed")
                .tag("tenant", tenantId != null ? tenantId : "unknown")
                .tag("status", status != null ? status : "UNKNOWN")
                .tag("gateway", gateway != null ? gateway : "MOCK")
                .register(registry)
                .increment();

        if ("SUCCESS".equalsIgnoreCase(status)) {
            Counter.builder("aurum.payments.amount.paise")
                    .description("Total monetary volume settled in paise")
                    .tag("tenant", tenantId != null ? tenantId : "unknown")
                    .register(registry)
                    .increment(amountPaise);
        }
    }

    public void recordChitInstalment(String tenantId, long amountPaise) {
        Counter.builder("aurum.chit.collections.total")
                .description("Total number of gold savings scheme instalment collections")
                .tag("tenant", tenantId != null ? tenantId : "unknown")
                .register(registry)
                .increment();

        Counter.builder("aurum.chit.collections.paise")
                .description("Total amount collected for chit savings in paise")
                .tag("tenant", tenantId != null ? tenantId : "unknown")
                .register(registry)
                .increment(amountPaise);
    }

    public void recordRateTick(String source, long latencyMs) {
        Timer.builder("aurum.rates.tick.latency")
                .description("Time taken to fetch and lock live bullion rates")
                .tag("source", source != null ? source : "MOCK")
                .register(registry)
                .record(latencyMs, TimeUnit.MILLISECONDS);
    }

    public void recordOrderPlaced(String tenantId) {
        Counter.builder("aurum.orders.placed")
                .description("Total number of e-commerce jewellery orders placed")
                .tag("tenant", tenantId != null ? tenantId : "unknown")
                .register(registry)
                .increment();
    }
}
