package com.atharva.electricityservicemanagement.platform.controller;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.platform.dto.request.GenerateBillRequest;
import com.atharva.electricityservicemanagement.platform.dto.request.TenantBillingStatusUpdateRequest;
import com.atharva.electricityservicemanagement.platform.dto.response.AllTenantBillingResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.TenantBillingResponse;
import com.atharva.electricityservicemanagement.platform.service.TenantBillingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequiredArgsConstructor
@RequestMapping("/platform/tenant-billing")
public class TenantBillingController {
    private final TenantBillingService tenantBillingService;

    @PostMapping
    public ResponseEntity<ApplicationResponse<SingleResponse>>generateBill(@Valid @RequestBody GenerateBillRequest generateBillRequest){
        ApplicationResponse<SingleResponse>applicationResponse=new ApplicationResponse<>(tenantBillingService.generateBill(generateBillRequest));
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationResponse);
    }

    @GetMapping("/tenant/{tenantId}/page/{pageNo}")
    public ResponseEntity<ApplicationResponse<PageResponse<TenantBillingResponse>>>getAllBillsOfTenant(
            @PathVariable String tenantId,
            @PathVariable int pageNo,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection
    ){
        ApplicationResponse<PageResponse<TenantBillingResponse>>applicationResponse=new ApplicationResponse<>(tenantBillingService.getALlBillsOfTenant(tenantId,pageNo,size,name,sortDirection));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @GetMapping("/page/{pageNo}")
    public ResponseEntity<ApplicationResponse<PageResponse<AllTenantBillingResponse>>>getAllBillsOfAllTenants(
            @PathVariable int pageNo,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection
    ){
        ApplicationResponse<PageResponse<AllTenantBillingResponse>>applicationResponse=new ApplicationResponse<>(tenantBillingService.getALlBillsOfAllTenant(pageNo,size,name,sortDirection));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @PatchMapping("/status/{billingId}")
    public ResponseEntity<ApplicationResponse<SingleResponse>>updateBillingStatus(@PathVariable Long billingId, @Valid @RequestBody TenantBillingStatusUpdateRequest tenantBillingStatusUpdateRequest){
        ApplicationResponse<SingleResponse>applicationResponse=new ApplicationResponse<>(tenantBillingService.updateBillStatus(billingId,tenantBillingStatusUpdateRequest));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }
}
