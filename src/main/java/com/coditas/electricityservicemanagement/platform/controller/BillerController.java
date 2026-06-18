package com.coditas.electricityservicemanagement.platform.controller;

import com.coditas.electricityservicemanagement.common.dto.response.SingleResponse;
import com.coditas.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.coditas.electricityservicemanagement.platform.dto.response.CustomerMeterResponseForBill;
import com.coditas.electricityservicemanagement.platform.entity.PlatformUsers;
import com.coditas.electricityservicemanagement.platform.service.BillerService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/platform/biller")
public class BillerController {
    private final BillerService billerService;

    @GetMapping
    public ResponseEntity<ApplicationResponse<List<CustomerMeterResponseForBill>>>getAllCustomerMeterForBilling(@RequestParam String tenantId, @RequestParam String areaName, @AuthenticationPrincipal PlatformUsers biller){
        ApplicationResponse<List<CustomerMeterResponseForBill>>applicationResponse=new ApplicationResponse<>(billerService.getAllCustomerMeterForBilling(tenantId,areaName,biller));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @PostMapping("/meter/generate-reading")
    public ResponseEntity<ApplicationResponse<SingleResponse>>generateMeterReadings(@RequestParam String customerMeterNo, @AuthenticationPrincipal PlatformUsers biller,@RequestParam String tenantId){
        ApplicationResponse<SingleResponse>applicationResponse=new ApplicationResponse<>(billerService.generateMeterReadings(tenantId,customerMeterNo,biller));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

}
