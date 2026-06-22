package com.coditas.electricityservicemanagement.platform.controller;

import com.coditas.electricityservicemanagement.common.dto.response.PageResponse;
import com.coditas.electricityservicemanagement.common.dto.response.SingleResponse;
import com.coditas.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.coditas.electricityservicemanagement.platform.dto.response.CustomerMeterResponseForBill;
import com.coditas.electricityservicemanagement.platform.entity.PlatformUsers;
import com.coditas.electricityservicemanagement.platform.service.BillerService;
import com.coditas.electricityservicemanagement.tenant.dto.request.CustomerMeterBillRequest;
import com.coditas.electricityservicemanagement.tenant.dto.request.MeterReadingRequest;
import com.coditas.electricityservicemanagement.tenant.dto.response.MeterReadingResponseForBiller;
import lombok.RequiredArgsConstructor;
import org.hibernate.query.Page;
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
    public ResponseEntity<ApplicationResponse<PageResponse<CustomerMeterResponseForBill>>>getAllCustomerMeterForBilling(
            @RequestParam String tenantId,
            @RequestParam String areaName,
            @AuthenticationPrincipal PlatformUsers biller,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection
    ){
        ApplicationResponse<PageResponse<CustomerMeterResponseForBill>>applicationResponse=new ApplicationResponse<>(billerService.getAllCustomerMeterForBilling(tenantId,areaName,biller,page,size,name,sortDirection));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }



    @PostMapping("/meter/generate-reading")
    public ResponseEntity<ApplicationResponse<SingleResponse>>generateMeterReadings(@RequestBody MeterReadingRequest meterReadingRequest, @AuthenticationPrincipal PlatformUsers biller, @RequestParam String tenantId){
        ApplicationResponse<SingleResponse>applicationResponse=new ApplicationResponse<>(billerService.generateMeterReadings(tenantId,meterReadingRequest,biller));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @GetMapping("/meter/meter-readings/biller/{billerId}")
    public ResponseEntity<ApplicationResponse<PageResponse<MeterReadingResponseForBiller>>>getMeterReadings(
            @RequestParam String tenantId,
            @RequestParam String areaName,
            @AuthenticationPrincipal PlatformUsers biller,
            @PathVariable Long billerId,

            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection
    ){
        ApplicationResponse<PageResponse<MeterReadingResponseForBiller>>applicationResponse=new ApplicationResponse<>(
                billerService.getMeterReadings(tenantId,areaName,biller,billerId,page,size,name,sortDirection));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @PostMapping("/meter/generate-bill")
    public ResponseEntity<ApplicationResponse<SingleResponse>>generateMeterBill(@RequestBody CustomerMeterBillRequest customerMeterBillRequest, @AuthenticationPrincipal PlatformUsers biller, @RequestParam String tenantId){
        ApplicationResponse<SingleResponse>applicationResponse=new ApplicationResponse<>(billerService.generateMeterBill(tenantId,customerMeterBillRequest,biller));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }


}
