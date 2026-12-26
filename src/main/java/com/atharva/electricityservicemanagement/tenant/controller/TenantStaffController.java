package com.atharva.electricityservicemanagement.tenant.controller;

import com.atharva.electricityservicemanagement.common.dto.request.AccountStatusRequest;
import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantStaffResponse;
import com.atharva.electricityservicemanagement.tenant.entity.TenantUsers;
import com.atharva.electricityservicemanagement.tenant.enums.RoleType;
import com.atharva.electricityservicemanagement.tenant.service.TenantStaffService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/tenant/staff")
public class TenantStaffController {
    private final TenantStaffService tenantStaffService;

    @Operation(summary = "List the staff of the own provider",description = "All filters are optional. Search looks at name and email. Sort by id, username or fullName")
    @GetMapping
    public ResponseEntity<ApplicationResponse<PageResponse<TenantStaffResponse>>> getStaff(
            @RequestParam(required = false) RoleType role,
            @RequestParam(required = false) Boolean enabled,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection
    ){
        return ResponseEntity.ok(new ApplicationResponse<>(tenantStaffService.getStaff(role,enabled,search,page,size,name,sortDirection)));
    }

    @GetMapping("/{staffId}")
    public ResponseEntity<ApplicationResponse<TenantStaffResponse>> getStaffMember(@PathVariable Long staffId){
        return ResponseEntity.ok(new ApplicationResponse<>(tenantStaffService.getStaffMember(staffId)));
    }

    @Operation(summary = "Enable or disable a staff account",description = "Only for less senior staff")
    @PatchMapping("/{staffId}/status")
    public ResponseEntity<ApplicationResponse<TenantStaffResponse>> changeAccountStatus(@PathVariable Long staffId,@Valid @RequestBody AccountStatusRequest accountStatusRequest,@AuthenticationPrincipal TenantUsers tenantUser){
        return ResponseEntity.ok(new ApplicationResponse<>(tenantStaffService.changeAccountStatus(staffId,accountStatusRequest,tenantUser)));
    }
}
