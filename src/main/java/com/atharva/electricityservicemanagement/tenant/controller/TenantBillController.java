package com.atharva.electricityservicemanagement.tenant.controller;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterBillResponse;
import com.atharva.electricityservicemanagement.platform.enums.BillingStatus;
import com.atharva.electricityservicemanagement.tenant.dto.request.BillFilter;
import com.atharva.electricityservicemanagement.tenant.service.BillingService;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;

//read only. The token decides the tenant, and every staff member may see the bills of their own provider
@RestController
@RequiredArgsConstructor
@RequestMapping("/tenant/bill")
public class TenantBillController {
    private final BillingService billingService;

    @Operation(summary = "List the electricity bills of the own customers",description = "Month looks like 2026-12. Sort by id, generatedAt, dueDate or totalAmount")
    @GetMapping
    public ResponseEntity<ApplicationResponse<PageResponse<CustomerMeterBillResponse>>> getBills(
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) String meterNo,
            @RequestParam(required = false) BillingStatus status,
            @RequestParam(required = false) YearMonth month,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection
    ){
        return ResponseEntity.ok(new ApplicationResponse<>(billingService.getBills(customerId,new BillFilter(meterNo,status,month),page,size,name,sortDirection)));
    }

    @GetMapping("/{billId}")
    public ResponseEntity<ApplicationResponse<CustomerMeterBillResponse>> getBill(@PathVariable Long billId){
        return ResponseEntity.ok(new ApplicationResponse<>(billingService.getBill(billId)));
    }
}
