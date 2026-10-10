package com.aurum.staff.api;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class StaffDtos {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StaffDto {
        private UUID id;
        private UUID tenantId;
        private UUID branchId;
        private String branchName;
        private String code;
        private String name;
        private String phone;
        private String email;
        private String designation;
        private String photoUrl;
        private LocalDate joiningDate;
        private String status;
        private List<String> roles;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateStaffRequest {
        @NotBlank(message = "Staff code is required")
        private String code;

        @NotBlank(message = "Name is required")
        private String name;

        @NotBlank(message = "Phone number is required")
        private String phone;

        private String email;
        private String designation;
        private UUID branchId;

        @NotBlank(message = "Initial password is required")
        private String password;

        private List<String> roles;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateStaffRequest {
        private String name;
        private String phone;
        private String email;
        private String designation;
        private UUID branchId;
        private String status;
        private List<String> roles;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BranchDto {
        private UUID id;
        private UUID tenantId;
        private String code;
        private String name;
        private String phone;
        private String email;
        private String address;
        private String city;
        private String state;
        private String pincode;
        private boolean isHeadOffice;
        private String status;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateBranchRequest {
        @NotBlank(message = "Branch code is required")
        private String code;

        @NotBlank(message = "Branch name is required")
        private String name;

        private String phone;
        private String email;
        private String address;
        private String city;
        private String state;
        private String pincode;
        private boolean isHeadOffice;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RoleDto {
        private UUID id;
        private String name;
        private String description;
        private boolean isSystem;
        private List<String> permissions;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdatePermissionsRequest {
        private List<String> permissions;
    }
}
