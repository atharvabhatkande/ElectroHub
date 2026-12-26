package com.atharva.electricityservicemanagement.platform.controller;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterBillResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterResponse;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.enums.BillingStatus;
import com.atharva.electricityservicemanagement.platform.service.MasterCustomerService;
import com.atharva.electricityservicemanagement.tenant.dto.request.BillFilter;
import com.atharva.electricityservicemanagement.tenant.dto.request.ComplaintRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.ComplaintResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.CustomerDetailsResponse;
import com.atharva.electricityservicemanagement.tenant.enums.ComplaintStatus;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;

@RestController
@RequiredArgsConstructor
@RequestMapping("/platform/customer")
public class MasterCustomerController {
    private final MasterCustomerService masterCustomerService;

    @GetMapping("/meters")
    public ResponseEntity<ApplicationResponse<PageResponse<CustomerMeterResponse>>>getProviderCustomerMeters(
            @RequestParam String tenantId,
            @AuthenticationPrincipal PlatformUsers customer,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection
    ){
    ApplicationResponse<PageResponse<CustomerMeterResponse>>applicationResponse=new ApplicationResponse<>(masterCustomerService.getProviderCustomerMeters(
            tenantId,
            customer,
            page,
            size,
            name,
            sortDirection
    ));

    return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @Operation(summary = "The own bills at a provider",description = "Month looks like 2026-12. Sort by id, generatedAt, dueDate or totalAmount")
    @GetMapping("/bills")
    public ResponseEntity<ApplicationResponse<PageResponse<CustomerMeterBillResponse>>>getProviderCustomerMeterBills(
            @RequestParam String tenantId,
            @AuthenticationPrincipal PlatformUsers customer,
            @RequestParam(required = false) String meterNo,
            @RequestParam(required = false) BillingStatus status,
            @RequestParam(required = false) YearMonth month,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection
    ){
        ApplicationResponse<PageResponse<CustomerMeterBillResponse>>applicationResponse=new ApplicationResponse<>(masterCustomerService.getProviderCustomerMeterBills(
                tenantId,
                customer,
                new BillFilter(meterNo,status,month),
                page,
                size,
                name,
                sortDirection
        ));

        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @GetMapping("/bills/{billId}")
    public ResponseEntity<ApplicationResponse<CustomerMeterBillResponse>> getBill(@PathVariable Long billId,@RequestParam String tenantId,@AuthenticationPrincipal PlatformUsers customer){
        return ResponseEntity.ok(new ApplicationResponse<>(masterCustomerService.getBill(tenantId,customer,billId)));
    }

    @Operation(summary = "The own profile at a provider, with addresses and connections")
    @GetMapping("/profile")
    public ResponseEntity<ApplicationResponse<CustomerDetailsResponse>> getOwnDetails(@RequestParam String tenantId,@AuthenticationPrincipal PlatformUsers customer){
        return ResponseEntity.ok(new ApplicationResponse<>(masterCustomerService.getOwnDetails(tenantId,customer)));
    }

    @Operation(summary = "Report a problem with an own meter")
    @PostMapping("/complaints")
    public ResponseEntity<ApplicationResponse<SingleResponse>> createComplaint(@RequestParam String tenantId,@Valid @RequestBody ComplaintRequest complaintRequest,@AuthenticationPrincipal PlatformUsers customer){
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApplicationResponse<>(masterCustomerService.createComplaint(tenantId,customer,complaintRequest)));
    }

    @Operation(summary = "The own complaints",description = "Sort by id or createdAt")
    @GetMapping("/complaints")
    public ResponseEntity<ApplicationResponse<PageResponse<ComplaintResponse>>> getComplaints(
            @RequestParam String tenantId,
            @AuthenticationPrincipal PlatformUsers customer,
            @RequestParam(required = false) ComplaintStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection
    ){
        return ResponseEntity.ok(new ApplicationResponse<>(masterCustomerService.getComplaints(tenantId,customer,status,page,size,name,sortDirection)));
    }

    @GetMapping("/complaints/{complaintId}")
    public ResponseEntity<ApplicationResponse<ComplaintResponse>> getComplaint(@PathVariable Long complaintId,@RequestParam String tenantId,@AuthenticationPrincipal PlatformUsers customer){
        return ResponseEntity.ok(new ApplicationResponse<>(masterCustomerService.getComplaint(tenantId,customer,complaintId)));
    }
}
