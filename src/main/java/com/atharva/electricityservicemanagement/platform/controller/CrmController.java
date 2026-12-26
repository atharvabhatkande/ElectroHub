package com.atharva.electricityservicemanagement.platform.controller;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.platform.dto.request.CustomerOnBoardRequest;
import com.atharva.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.CrmMeterDetailsResponse;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.service.CrmService;
import com.atharva.electricityservicemanagement.tenant.dto.request.CustomerUpdateRequest;
import com.atharva.electricityservicemanagement.tenant.dto.request.MeterConnectionRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.CustomerDetailsResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.CustomerResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantLocationResponse;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/platform/crm")
public class CrmController {
    private final CrmService crmService;

    @PostMapping("/customer/on-board")
    public ResponseEntity<ApplicationResponse<SingleResponse>> onBoardCustomerToTenant(@Valid @RequestBody CustomerOnBoardRequest customerOnBoardRequest,@AuthenticationPrincipal PlatformUsers platformUser){
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApplicationResponse<>(crmService.addCustomer(customerOnBoardRequest,platformUser)));
    }

    @Operation(summary = "List the customers of a provider",description = "An agent sees the customers they added, a head those in their locations. cityId and areaId are ids of the provider. Search looks at name, email and mobile number. Sort by id, name or username")
    @GetMapping("/customer")
    public ResponseEntity<ApplicationResponse<PageResponse<CustomerResponse>>> getCustomers(
            @AuthenticationPrincipal PlatformUsers platformUser,
            @RequestParam String tenantId,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) Long cityId,
            @RequestParam(required = false) Long areaId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection
    ){
        return ResponseEntity.ok(new ApplicationResponse<>(crmService.getCustomers(tenantId,search,cityId,areaId,page,size,name,sortDirection,platformUser)));
    }

    @Operation(summary = "One customer with addresses and connections")
    @GetMapping("/customer/{customerId}")
    public ResponseEntity<ApplicationResponse<CustomerDetailsResponse>> getCustomer(@PathVariable Long customerId,@RequestParam String tenantId,@AuthenticationPrincipal PlatformUsers platformUser){
        return ResponseEntity.ok(new ApplicationResponse<>(crmService.getCustomer(tenantId,customerId,platformUser)));
    }

    @PatchMapping("/customer/{customerId}")
    public ResponseEntity<ApplicationResponse<SingleResponse>> updateCustomer(@PathVariable Long customerId,@RequestParam String tenantId,@Valid @RequestBody CustomerUpdateRequest customerUpdateRequest,@AuthenticationPrincipal PlatformUsers platformUser){
        return ResponseEntity.ok(new ApplicationResponse<>(crmService.updateCustomer(tenantId,customerId,customerUpdateRequest,platformUser)));
    }

    @Operation(summary = "Find the location ids of a provider",description = "Search looks at area name and pincode")
    @GetMapping("/tenant/locations")
    public ResponseEntity<ApplicationResponse<PageResponse<TenantLocationResponse>>> searchLocations(
            @RequestParam String tenantId,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size
    ){
        return ResponseEntity.ok(new ApplicationResponse<>(crmService.searchLocations(tenantId,search,page,size)));
    }

    @GetMapping("/tenant/meter-details")
    public ResponseEntity<ApplicationResponse<PageResponse<CrmMeterDetailsResponse>>> getMeterDetails(
            @RequestParam String tenantId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection
    ){
        return ResponseEntity.ok(new ApplicationResponse<>(crmService.getMeterDetails(tenantId,page,size,name,sortDirection)));
    }

    @PostMapping("/meter-connection")
    public ResponseEntity<ApplicationResponse<SingleResponse>> createMeterConnection(@Valid @RequestBody MeterConnectionRequest meterConnectionRequest,@AuthenticationPrincipal PlatformUsers platformUser){
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApplicationResponse<>(crmService.createMeterConnection(meterConnectionRequest,platformUser)));
    }
}
