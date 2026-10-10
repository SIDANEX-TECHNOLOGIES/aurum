package com.aurum.staff.api;

import com.aurum.common.api.ApiResponse;
import com.aurum.staff.api.StaffDtos.*;
import com.aurum.staff.service.BranchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/branches")
@RequiredArgsConstructor
@Tag(name = "Branch Master", description = "Store branches and head office management")
public class BranchController {

    private final BranchService branchService;

    @GetMapping
    @Operation(summary = "List all branches for current tenant")
    public ResponseEntity<ApiResponse<List<BranchDto>>> listBranches() {
        return ResponseEntity.ok(ApiResponse.ok(branchService.listBranches()));
    }

    @PostMapping
    @Operation(summary = "Create a new branch")
    public ResponseEntity<ApiResponse<BranchDto>> createBranch(@Valid @RequestBody CreateBranchRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Branch created successfully", branchService.createBranch(request)));
    }
}
