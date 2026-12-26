package com.atharva.electricityservicemanagement.platform.controller;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterBillResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterResponse;
import com.atharva.electricityservicemanagement.platform.service.MasterCustomerService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/platform/customer")
public class MasterCustomerController {
    private final MasterCustomerService masterCustomerService;

    @GetMapping("/meters")
    public ResponseEntity<ApplicationResponse<PageResponse<CustomerMeterResponse>>>getProviderCustomerMeters(
            @RequestParam String tenantId,
            @RequestParam String username,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection
    ){
    ApplicationResponse<PageResponse<CustomerMeterResponse>>applicationResponse=new ApplicationResponse<>(masterCustomerService.getProviderCustomerMeters(
            tenantId,
            username,
            page,
            size,
            name,
            sortDirection
    ));

    return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @GetMapping("/bills")
    public ResponseEntity<ApplicationResponse<PageResponse<CustomerMeterBillResponse>>>getProviderCustomerMeterBills(
            @RequestParam String tenantId,
            @RequestParam String username,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection
    ){
        ApplicationResponse<PageResponse<CustomerMeterBillResponse>>applicationResponse=new ApplicationResponse<>(masterCustomerService.getProviderCustomerMeterBills(
                tenantId,
                username,
                page,
                size,
                name,
                sortDirection
        ));

        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

}
