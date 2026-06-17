package com.coditas.electricityservicemanagement.platform.controller;

import com.coditas.electricityservicemanagement.common.dto.response.SingleResponse;
import com.coditas.electricityservicemanagement.platform.dto.response.*;
import com.coditas.electricityservicemanagement.platform.entity.CustomerMeterConnectionRequest;
import com.coditas.electricityservicemanagement.platform.entity.PlatformUsers;
import com.coditas.electricityservicemanagement.platform.service.CityHeadService;
import com.coditas.electricityservicemanagement.platform.service.CustomerMeterConnectionRequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/platform/city-head")
public class CityHeadController {
    private final CityHeadService cityHeadService;
    private final CustomerMeterConnectionRequestService customerMeterConnectionRequestService;

    @GetMapping
    public ResponseEntity<ApplicationResponse<List<CustomerMeterConnectionResponse>>>getCustomerMeterConnections(
            @RequestParam String connectionStatus ,
            @RequestParam String username,
            @RequestParam Long areaId,
            @RequestParam String tenantId,
            @RequestParam int pageNo,
            @AuthenticationPrincipal PlatformUsers cityHead
    ){
        ApplicationResponse<List<CustomerMeterConnectionResponse>>applicationResponse=new ApplicationResponse<>(
                cityHeadService.getCustomerMeterConnections(connectionStatus,username,areaId,tenantId,pageNo,cityHead));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @GetMapping("/all")
    public ResponseEntity<ApplicationResponse<List<AllCustomerMeterConnectionResponse>>>getAllCustomerMeterConnections(
            @RequestParam String connectionStatus,
            @RequestParam String cityName,
            @RequestParam String tenantId,
            @RequestParam int pageNo,
            @AuthenticationPrincipal PlatformUsers cityHead
    ){
     ApplicationResponse<List<AllCustomerMeterConnectionResponse>>applicationResponse=new ApplicationResponse<>(
             cityHeadService.getAllCustomerMeterConnections(connectionStatus,cityName,tenantId,pageNo,cityHead));
     return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);

    }

    @GetMapping("/area/{areaName}")
    public ResponseEntity<ApplicationResponse<List<CustomerMeterConnectionResponseForArea>>>getAllCustomerMeterConnectionsOfArea(
            @RequestParam String connectionStatus,
            @PathVariable String areaName,
            @RequestParam String tenantId,
            @RequestParam int pageNo,
            @AuthenticationPrincipal PlatformUsers cityHead
    ){
        ApplicationResponse<List<CustomerMeterConnectionResponseForArea>>applicationResponse=new ApplicationResponse<>(
                cityHeadService.getCustomerMeterConnectionsOfArea(connectionStatus,areaName,tenantId,pageNo,cityHead));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }


    @PostMapping("/meter-connection")
    public ResponseEntity<ApplicationResponse<SingleResponse>>createCustomerMeterConnectionRequest(@RequestBody CustomerMeterConnectionRequestDto customerMeterConnectionRequestDto,@RequestParam String tenantId){
        ApplicationResponse<SingleResponse>applicationResponse=new ApplicationResponse<>(customerMeterConnectionRequestService.createCustomerMeterConnectionRequest(customerMeterConnectionRequestDto,tenantId));
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationResponse);
    }





}
