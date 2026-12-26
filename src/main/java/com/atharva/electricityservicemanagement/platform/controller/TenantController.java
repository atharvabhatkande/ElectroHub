package com.atharva.electricityservicemanagement.platform.controller;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.platform.dto.request.TenantOnBoardRequest;
import com.atharva.electricityservicemanagement.platform.dto.request.TenantUpdateRequest;
import com.atharva.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.TenantResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.UpdateResponse;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.service.TenantService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/platform/tenant")
@RequiredArgsConstructor
public class TenantController {
    private final TenantService tenantService;


    @PostMapping("/onboard")
    public ResponseEntity<ApplicationResponse<SingleResponse>> onBoardTenant(@Valid @RequestBody TenantOnBoardRequest tenant, @AuthenticationPrincipal PlatformUsers platformUser){
        ApplicationResponse<SingleResponse>applicationResponse=new ApplicationResponse<>(tenantService.onBoardTenant(tenant,platformUser));
        return  ResponseEntity.status(HttpStatus.CREATED).body(applicationResponse);
    }

    @GetMapping("/page/{pageNo}")
    public ResponseEntity<ApplicationResponse<PageResponse<TenantResponse>>> getAllTenants(
            @AuthenticationPrincipal PlatformUsers platformUser,
            @PathVariable int pageNo,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection
    ){
        ApplicationResponse<PageResponse<TenantResponse>>applicationResponse=new ApplicationResponse<>(tenantService.getAllTenants(platformUser,pageNo,size,name,sortDirection));
        return  ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }
    @GetMapping("/{tenantId}")
    public ResponseEntity<ApplicationResponse<TenantResponse>> getTenant(@AuthenticationPrincipal PlatformUsers platformUser,@PathVariable String tenantId){
        ApplicationResponse<TenantResponse>applicationResponse=new ApplicationResponse<>(tenantService.getTenant(tenantId,platformUser));
        return  ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @PatchMapping("/{tenantId}")
    public ResponseEntity<ApplicationResponse<UpdateResponse>> updateTenantData( @PathVariable String tenantId,@Valid @RequestBody TenantUpdateRequest tenantUpdateRequest,@AuthenticationPrincipal PlatformUsers platformUser){
        ApplicationResponse<UpdateResponse>applicationResponse=new ApplicationResponse<>(tenantService.updateTenantData(tenantId,tenantUpdateRequest,platformUser));
        return  ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }


}
