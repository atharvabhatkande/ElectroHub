package com.atharva.electricityservicemanagement.tenant.controller;

import com.atharva.electricityservicemanagement.common.dto.request.NameUpdateRequest;
import com.atharva.electricityservicemanagement.common.dto.response.CurrentUserResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.atharva.electricityservicemanagement.tenant.entity.TenantUsers;
import com.atharva.electricityservicemanagement.tenant.service.TenantCurrentUserService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/tenant/me")
public class TenantCurrentUserController {
    private final TenantCurrentUserService tenantCurrentUserService;

    @Operation(summary = "The logged-in tenant user, with role and electricity provider")
    @GetMapping
    public ResponseEntity<ApplicationResponse<CurrentUserResponse>> getCurrentUser(@AuthenticationPrincipal TenantUsers tenantUser){
        return ResponseEntity.ok(new ApplicationResponse<>(tenantCurrentUserService.getCurrentUser(tenantUser)));
    }

    @Operation(summary = "Change the own name")
    @PatchMapping
    public ResponseEntity<ApplicationResponse<CurrentUserResponse>> updateName(@Valid @RequestBody NameUpdateRequest nameUpdateRequest,@AuthenticationPrincipal TenantUsers tenantUser){
        return ResponseEntity.ok(new ApplicationResponse<>(tenantCurrentUserService.updateName(nameUpdateRequest,tenantUser)));
    }
}
