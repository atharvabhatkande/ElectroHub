package com.atharva.electricityservicemanagement.platform.controller;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.ProviderResponse;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.service.TenantService;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/platform/providers")
public class ProviderController {
    private final TenantService tenantService;

    @Operation(summary = "Names and ids of the active providers",description = "A customer sees only their own providers")
    @GetMapping
    public ResponseEntity<ApplicationResponse<PageResponse<ProviderResponse>>> getProviders(
            @AuthenticationPrincipal PlatformUsers platformUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size
    ){
        return ResponseEntity.ok(new ApplicationResponse<>(tenantService.getProviders(platformUser,page,size)));
    }
}
