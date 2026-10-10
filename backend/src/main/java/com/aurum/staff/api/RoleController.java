package com.aurum.staff.api;

import com.aurum.common.api.ApiResponse;
import com.aurum.staff.api.StaffDtos.*;
import com.aurum.staff.service.RoleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/roles")
@RequiredArgsConstructor
@Tag(name = "Roles & Permissions", description = "Role-based access control and permissions matrix")
public class RoleController {

    private final RoleService roleService;

    @GetMapping
    @Operation(summary = "List all roles and their assigned permissions for current tenant")
    public ResponseEntity<ApiResponse<List<RoleDto>>> listRoles() {
        return ResponseEntity.ok(ApiResponse.ok(roleService.listRoles()));
    }

    @PutMapping("/{id}/permissions")
    @Operation(summary = "Update fine-grained permissions for a role")
    public ResponseEntity<ApiResponse<RoleDto>> updateRolePermissions(
            @PathVariable UUID id,
            @Valid @RequestBody UpdatePermissionsRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Role permissions updated", roleService.updateRolePermissions(id, request)));
    }
}
