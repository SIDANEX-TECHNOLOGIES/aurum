package com.aurum.order.service;

import com.aurum.catalog.api.CatalogDtos.PriceBreakdownDto;
import com.aurum.catalog.domain.PincodeServiceability;
import com.aurum.catalog.domain.Product;
import com.aurum.catalog.repo.PincodeServiceabilityRepository;
import com.aurum.catalog.repo.ProductRepository;
import com.aurum.catalog.service.PricingService;
import com.aurum.customer.domain.Customer;
import com.aurum.customer.repo.CustomerRepository;
import com.aurum.order.adapter.LogisticsProvider;
import com.aurum.order.api.OrderDtos.*;
import com.aurum.order.domain.Order;
import com.aurum.order.domain.OrderItem;
import com.aurum.order.domain.OrderTimeline;
import com.aurum.order.repo.OrderItemRepository;
import com.aurum.order.repo.OrderRepository;
import com.aurum.order.repo.OrderTimelineRepository;
import com.aurum.scheme.domain.RedemptionVoucher;
import com.aurum.scheme.repo.RedemptionVoucherRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderTimelineRepository timelineRepository;
    private final ProductRepository productRepository;
    private final PincodeServiceabilityRepository pincodeRepository;
    private final CustomerRepository customerRepository;
    private final RedemptionVoucherRepository voucherRepository;
    private final PricingService pricingService;
    private final LogisticsProvider logisticsProvider;

    /**
     * Creates a customer e-commerce order with live bullion pricing, stock validation,
     * optional matured scheme voucher discount ("Pay with savings scheme"), and timeline tracking.
     */
    @Transactional
    public OrderDto createOrder(UUID tenantId, CreateOrderRequest req) {
        Customer customer = customerRepository.findByTenantIdAndId(tenantId, req.getCustomerId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found: " + req.getCustomerId()));

        long orderCount = orderRepository.countByTenantId(tenantId);
        String orderNumber = String.format("ORD-%d-%05d", LocalDate.now().getYear(), orderCount + 1);

        long totalMetalPaise = 0L;
        long totalMakingPaise = 0L;
        long totalStonePaise = 0L;
        long totalSubtotalPaise = 0L;
        long totalGstPaise = 0L;

        List<OrderItem> itemsToSave = new ArrayList<>();

        for (CreateOrderItemRequest itemReq : req.getItems()) {
            Product product = productRepository.findByTenantIdAndId(tenantId, itemReq.getProductId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found: " + itemReq.getProductId()));

            if (product.getStockQuantity() < itemReq.getQuantity()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        String.format("Insufficient stock for %s: available %d, requested %d",
                                product.getName(), product.getStockQuantity(), itemReq.getQuantity()));
            }

            // Calculate live retail price snapshot
            PriceBreakdownDto price = pricingService.calculatePrice(tenantId, product);

            int qty = itemReq.getQuantity();
            long itemMetal = price.getMetalAmountPaise() * qty;
            long itemMaking = price.getMakingChargePaise() * qty;
            long itemStone = price.getStoneAmountPaise() * qty;
            long itemGst = price.getGstPaise() * qty;
            long itemTotal = price.getTotalPayablePaise() * qty;

            totalMetalPaise += itemMetal;
            totalMakingPaise += itemMaking;
            totalStonePaise += itemStone;
            totalSubtotalPaise += (price.getSubtotalPaise() * qty);
            totalGstPaise += itemGst;

            OrderItem orderItem = OrderItem.builder()
                    .tenantId(tenantId)
                    .product(product)
                    .quantity(qty)
                    .unitPricePaise(price.getTotalPayablePaise())
                    .metalRatePaisePerGram(price.getMetalRatePaisePerGram())
                    .netWeightGrams(product.getNetWeightGrams())
                    .makingChargePaise(itemMaking)
                    .stonePricePaise(itemStone)
                    .gstPaise(itemGst)
                    .totalItemPaise(itemTotal)
                    .productSnapshotJson(String.format("{\"name\":\"%s\",\"sku\":\"%s\",\"purity\":\"%s\"}",
                            product.getName(), product.getSku(), product.getPurity()))
                    .build();

            itemsToSave.add(orderItem);

            // Deduct stock
            product.setStockQuantity(product.getStockQuantity() - qty);
            productRepository.save(product);
        }

        // Pincode Shipping Calculation
        long shippingPaise = 0L;
        Optional<PincodeServiceability> pincodeOpt = pincodeRepository.findByTenantIdAndPincode(tenantId, req.getShippingPincode().trim());
        if (pincodeOpt.isPresent()) {
            shippingPaise = pincodeOpt.get().getShippingChargePaise();
        }

        // Scheme Voucher Discount ("Pay with Savings Scheme")
        long discountPaise = 0L;
        if (req.getSchemeVoucherId() != null) {
            Optional<RedemptionVoucher> voucherOpt = voucherRepository.findById(req.getSchemeVoucherId())
                    .filter(v -> v.getTenantId().equals(tenantId));
            if (voucherOpt.isPresent()) {
                RedemptionVoucher v = voucherOpt.get();
                if ("ACTIVE".equalsIgnoreCase(v.getStatus())) {
                    discountPaise = v.getVoucherAmountPaise();
                    v.setStatus("CONSUMED");
                    voucherRepository.save(v);
                    log.info("Applied savings voucher {} for discount of ₹{}", v.getVoucherCode(), discountPaise / 100);
                }
            }
        }

        long grossPayable = totalSubtotalPaise + totalGstPaise + shippingPaise;
        long netPayable = Math.max(0L, grossPayable - discountPaise);

        Order order = Order.builder()
                .tenantId(tenantId)
                .orderNumber(orderNumber)
                .customerId(customer.getId())
                .status("PLACED")
                .paymentStatus(netPayable == 0 ? "PAID" : "PENDING")
                .schemeVoucherId(req.getSchemeVoucherId())
                .metalAmountPaise(totalMetalPaise)
                .makingChargePaise(totalMakingPaise)
                .stoneAmountPaise(totalStonePaise)
                .subtotalPaise(totalSubtotalPaise)
                .gstPaise(totalGstPaise)
                .shippingPaise(shippingPaise)
                .discountPaise(discountPaise)
                .totalPayablePaise(netPayable)
                .shippingName(req.getShippingName().trim())
                .shippingPhone(req.getShippingPhone().trim())
                .shippingAddress(req.getShippingAddress().trim())
                .shippingPincode(req.getShippingPincode().trim())
                .build();

        Order savedOrder = orderRepository.save(order);

        for (OrderItem oi : itemsToSave) {
            oi.setOrder(savedOrder);
            orderItemRepository.save(oi);
        }

        // Add Initial Timeline Event
        timelineRepository.save(OrderTimeline.builder()
                .tenantId(tenantId)
                .orderId(savedOrder.getId())
                .status("PLACED")
                .title("Order Placed Successfully")
                .description(String.format("Order %s placed for %d items. Total: ₹%,d",
                        orderNumber, itemsToSave.size(), netPayable / 100))
                .actorType("CUSTOMER")
                .actorId(customer.getId())
                .build());

        return toOrderDto(savedOrder, customer.getName(), itemsToSave);
    }

    /**
     * Advances the order state machine (PLACED -> CONFIRMED -> PACKED -> SHIPPED -> DELIVERED).
     */
    @Transactional
    public OrderDto updateOrderStatus(UUID tenantId, UUID orderId, UpdateOrderStatusRequest req,
                                      UUID actorId, String actorType) {
        Order order = orderRepository.findByTenantIdAndId(tenantId, orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found: " + orderId));

        String oldStatus = order.getStatus();
        String newStatus = req.getStatus().toUpperCase().trim();
        order.setStatus(newStatus);

        // Logistics integration on SHIPPED
        if ("SHIPPED".equals(newStatus) && !"SHIPPED".equals(oldStatus)) {
            LogisticsProvider.ShipmentResult shipment = logisticsProvider.createShipment(
                    tenantId,
                    LogisticsProvider.ShipmentRequest.builder()
                            .orderNumber(order.getOrderNumber())
                            .customerName(order.getShippingName())
                            .customerPhone(order.getShippingPhone())
                            .deliveryAddress(order.getShippingAddress())
                            .pincode(order.getShippingPincode())
                            .declaredValuePaise(order.getTotalPayablePaise())
                            .weightKgs(0.15)
                            .build()
            );
            order.setAwbNumber(shipment.getAwbNumber());
            order.setCourierPartner(shipment.getCourierPartner());
        }

        if ("CANCELLED".equals(newStatus)) {
            order.setCancellationReason(req.getCancellationReason());
            // Restore inventory
            List<OrderItem> items = orderItemRepository.findByTenantIdAndOrderId(tenantId, order.getId());
            for (OrderItem oi : items) {
                Product p = oi.getProduct();
                p.setStockQuantity(p.getStockQuantity() + oi.getQuantity());
                productRepository.save(p);
            }
        }

        Order saved = orderRepository.save(order);

        // Append Timeline
        timelineRepository.save(OrderTimeline.builder()
                .tenantId(tenantId)
                .orderId(saved.getId())
                .status(newStatus)
                .title("Status Updated to " + newStatus)
                .description(req.getRemarks() != null ? req.getRemarks() : "Order transitioned to " + newStatus)
                .actorType(actorType != null ? actorType : "STAFF")
                .actorId(actorId)
                .build());

        List<OrderItem> items = orderItemRepository.findByTenantIdAndOrderId(tenantId, saved.getId());
        Customer cust = customerRepository.findByTenantIdAndId(tenantId, saved.getCustomerId()).orElse(null);

        return toOrderDto(saved, cust != null ? cust.getName() : "Customer", items);
    }

    /**
     * Real-time order tracking with AWB checkpoints.
     */
    @Transactional(readOnly = true)
    public TrackingResponse trackOrder(UUID tenantId, String orderNumber) {
        Order order = orderRepository.findByTenantIdAndOrderNumber(tenantId, orderNumber.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found: " + orderNumber));

        List<OrderTimeline> timeline = timelineRepository.findByTenantIdAndOrderIdOrderByCreatedAtAsc(tenantId, order.getId());
        List<String> checkpoints = new ArrayList<>();

        if (order.getAwbNumber() != null) {
            LogisticsProvider.TrackingResult tracking = logisticsProvider.trackShipment(tenantId, order.getAwbNumber());
            if (tracking.getCheckpoints() != null) {
                for (var cp : tracking.getCheckpoints()) {
                    checkpoints.add(String.format("%s - %s (%s)", cp.getStatus(), cp.getLocation(), cp.getRemarks()));
                }
            }
        }

        return TrackingResponse.builder()
                .orderNumber(order.getOrderNumber())
                .currentStatus(order.getStatus())
                .awbNumber(order.getAwbNumber())
                .courierPartner(order.getCourierPartner())
                .timeline(timeline.stream().map(t -> OrderTimelineDto.builder()
                        .status(t.getStatus())
                        .title(t.getTitle())
                        .description(t.getDescription())
                        .actorType(t.getActorType())
                        .createdAt(t.getCreatedAt())
                        .build()).toList())
                .checkpoints(checkpoints)
                .build();
    }

    @Transactional(readOnly = true)
    public List<OrderDto> getCustomerOrders(UUID tenantId, UUID customerId) {
        Customer cust = customerRepository.findByTenantIdAndId(tenantId, customerId).orElse(null);
        String custName = cust != null ? cust.getName() : "Customer";

        return orderRepository.findByTenantIdAndCustomerIdOrderByCreatedAtDesc(tenantId, customerId).stream()
                .map(o -> {
                    List<OrderItem> items = orderItemRepository.findByTenantIdAndOrderId(tenantId, o.getId());
                    return toOrderDto(o, custName, items);
                }).toList();
    }

    @Transactional(readOnly = true)
    public Page<OrderDto> listOrders(UUID tenantId, String status, Pageable pageable) {
        Page<Order> page;
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            page = orderRepository.findByTenantIdAndStatusOrderByCreatedAtDesc(tenantId, status.toUpperCase().trim(), pageable);
        } else {
            page = orderRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, pageable);
        }

        return page.map(o -> {
            Customer cust = customerRepository.findByTenantIdAndId(tenantId, o.getCustomerId()).orElse(null);
            List<OrderItem> items = orderItemRepository.findByTenantIdAndOrderId(tenantId, o.getId());
            return toOrderDto(o, cust != null ? cust.getName() : "Customer", items);
        });
    }

    public OrderDto toOrderDto(Order o, String customerName, List<OrderItem> items) {
        List<OrderTimeline> timeline = timelineRepository.findByTenantIdAndOrderIdOrderByCreatedAtAsc(o.getTenantId(), o.getId());

        List<OrderItemDto> itemDtos = items.stream().map(i -> OrderItemDto.builder()
                .id(i.getId())
                .productId(i.getProduct().getId())
                .productName(i.getProduct().getName())
                .sku(i.getProduct().getSku())
                .quantity(i.getQuantity())
                .unitPricePaise(i.getUnitPricePaise())
                .metalRatePaisePerGram(i.getMetalRatePaisePerGram())
                .netWeightGrams(i.getNetWeightGrams())
                .makingChargePaise(i.getMakingChargePaise())
                .stonePricePaise(i.getStonePricePaise())
                .gstPaise(i.getGstPaise())
                .totalItemPaise(i.getTotalItemPaise())
                .build()).toList();

        List<OrderTimelineDto> timelineDtos = timeline.stream().map(t -> OrderTimelineDto.builder()
                .status(t.getStatus())
                .title(t.getTitle())
                .description(t.getDescription())
                .actorType(t.getActorType())
                .createdAt(t.getCreatedAt())
                .build()).toList();

        return OrderDto.builder()
                .id(o.getId())
                .orderNumber(o.getOrderNumber())
                .customerId(o.getCustomerId())
                .customerName(customerName)
                .status(o.getStatus())
                .paymentStatus(o.getPaymentStatus())
                .paymentId(o.getPaymentId())
                .schemeVoucherId(o.getSchemeVoucherId())
                .metalAmountPaise(o.getMetalAmountPaise())
                .makingChargePaise(o.getMakingChargePaise())
                .stoneAmountPaise(o.getStoneAmountPaise())
                .subtotalPaise(o.getSubtotalPaise())
                .gstPaise(o.getGstPaise())
                .shippingPaise(o.getShippingPaise())
                .discountPaise(o.getDiscountPaise())
                .totalPayablePaise(o.getTotalPayablePaise())
                .shippingName(o.getShippingName())
                .shippingPhone(o.getShippingPhone())
                .shippingAddress(o.getShippingAddress())
                .shippingPincode(o.getShippingPincode())
                .awbNumber(o.getAwbNumber())
                .courierPartner(o.getCourierPartner())
                .cancellationReason(o.getCancellationReason())
                .createdAt(o.getCreatedAt())
                .items(itemDtos)
                .timeline(timelineDtos)
                .build();
    }
}
