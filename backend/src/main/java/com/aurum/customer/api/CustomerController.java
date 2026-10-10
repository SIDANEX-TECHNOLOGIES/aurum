package com.aurum.customer.api;

import com.aurum.common.api.ApiResponse;
import com.aurum.common.api.PageResponse;
import com.aurum.customer.api.CustomerDtos.*;
import com.aurum.customer.service.CustomerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/customers")
@RequiredArgsConstructor
@Tag(name = "Customer", description = "Customer Master, Search, Merge & 360 View")
public class CustomerController {

    private final CustomerService customerService;

    @GetMapping
    @Operation(summary = "Search customers with fuzzy match and pagination")
    public ResponseEntity<ApiResponse<PageResponse<CustomerResponse>>> searchCustomers(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID branchId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<CustomerResponse> result = customerService.searchCustomers(
                query, status, branchId, PageRequest.of(page, size, Sort.by("createdAt").descending()));
        return ResponseEntity.ok(ApiResponse.ok(PageResponse.from(result)));
    }

    @PostMapping
    @Operation(summary = "Create a customer profile (Counter / Staff registration)")
    public ResponseEntity<ApiResponse<CustomerResponse>> createCustomer(
            @Valid @RequestBody CreateCustomerRequest req,
            Authentication auth) {
        UUID actorId = auth != null ? UUID.fromString(auth.getName()) : null;
        CustomerResponse response = customerService.createCustomer(req, actorId, "STAFF");
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get customer details by ID")
    public ResponseEntity<ApiResponse<CustomerResponse>> getCustomerById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(customerService.getCustomerById(id)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update customer details")
    public ResponseEntity<ApiResponse<CustomerResponse>> updateCustomer(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCustomerRequest req,
            Authentication auth) {
        UUID actorId = auth != null ? UUID.fromString(auth.getName()) : null;
        return ResponseEntity.ok(ApiResponse.ok(customerService.updateCustomer(id, req, actorId, "STAFF")));
    }

    @GetMapping("/{id}/360")
    @Operation(summary = "Get complete Customer 360 profile view")
    public ResponseEntity<ApiResponse<Customer360Response>> getCustomer360(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(customerService.getCustomer360(id)));
    }

    @GetMapping("/{id}/timeline")
    @Operation(summary = "Get customer timeline event stream")
    public ResponseEntity<ApiResponse<List<CustomerTimelineResponse>>> getCustomerTimeline(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(customerService.getCustomerTimeline(id)));
    }

    @GetMapping("/by-phone/{phone}")
    @Operation(summary = "Lookup customer by phone number")
    public ResponseEntity<ApiResponse<CustomerResponse>> getCustomerByPhone(@PathVariable String phone) {
        return ResponseEntity.ok(ApiResponse.ok(customerService.getCustomerByPhone(phone)));
    }

    @PostMapping("/merge")
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER')")
    @Operation(summary = "Merge duplicate customer accounts")
    public ResponseEntity<ApiResponse<CustomerResponse>> mergeCustomers(
            @Valid @RequestBody MergeCustomerRequest req,
            Authentication auth) {
        UUID actorId = auth != null ? UUID.fromString(auth.getName()) : null;
        return ResponseEntity.ok(ApiResponse.ok(customerService.mergeCustomers(req, actorId)));
    }

    @GetMapping("/me")
    @Operation(summary = "Self-service customer profile for mobile app")
    public ResponseEntity<ApiResponse<CustomerResponse>> getCurrentCustomer(Authentication auth) {
        UUID customerId = UUID.fromString(auth.getName());
        return ResponseEntity.ok(ApiResponse.ok(customerService.getCustomerById(customerId)));
    }

    @PutMapping("/me")
    @Operation(summary = "Self-service update profile for mobile app")
    public ResponseEntity<ApiResponse<CustomerResponse>> updateCurrentCustomer(
            @Valid @RequestBody UpdateCustomerRequest req,
            Authentication auth) {
        UUID customerId = UUID.fromString(auth.getName());
        return ResponseEntity.ok(ApiResponse.ok(customerService.updateCustomer(customerId, req, customerId, "CUSTOMER")));
    }
}
