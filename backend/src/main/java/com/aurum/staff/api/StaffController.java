package com.aurum.staff.api;

import com.aurum.common.api.ApiResponse;
import com.aurum.staff.api.StaffDtos.*;
import com.aurum.staff.service.StaffService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/staff")
@RequiredArgsConstructor
@Tag(name = "Staff Master", description = "Staff member management and profiles")
public class StaffController {

    private final StaffService staffService;

    @GetMapping
    @Operation(summary = "List all staff members for current tenant")
    public ResponseEntity<ApiResponse<List<StaffDto>>> listStaff() {
        return ResponseEntity.ok(ApiResponse.ok(staffService.listStaff()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get staff member details by ID")
    public ResponseEntity<ApiResponse<StaffDto>> getStaffById(@PathVariable UUID id) {
        return staffService.getStaffById(id)
                .map(s -> ResponseEntity.ok(ApiResponse.ok(s)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    @Operation(summary = "Create a new staff member profile")
    public ResponseEntity<ApiResponse<StaffDto>> createStaff(@Valid @RequestBody CreateStaffRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Staff member created successfully", staffService.createStaff(request)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update staff member profile and roles")
    public ResponseEntity<ApiResponse<StaffDto>> updateStaff(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateStaffRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Staff member updated successfully", staffService.updateStaff(id, request)));
    }
}
