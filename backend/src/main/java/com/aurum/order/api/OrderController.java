package com.aurum.order.api;

import com.aurum.common.context.TenantContext;
import com.aurum.order.api.OrderDtos.*;
import com.aurum.order.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<OrderDto> createOrder(@Valid @RequestBody CreateOrderRequest req) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(orderService.createOrder(tenantId, req));
    }

    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<OrderDto>> getCustomerOrders(@PathVariable UUID customerId) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(orderService.getCustomerOrders(tenantId, customerId));
    }

    @GetMapping
    public ResponseEntity<Page<OrderDto>> listOrders(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(orderService.listOrders(tenantId, status, PageRequest.of(page, size)));
    }

    @PostMapping("/{id}/status")
    public ResponseEntity<OrderDto> updateOrderStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateOrderStatusRequest req
    ) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(orderService.updateOrderStatus(tenantId, id, req, null, "STAFF"));
    }

    @GetMapping("/track/{orderNumber}")
    public ResponseEntity<TrackingResponse> trackOrder(@PathVariable String orderNumber) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(orderService.trackOrder(tenantId, orderNumber));
    }
}
