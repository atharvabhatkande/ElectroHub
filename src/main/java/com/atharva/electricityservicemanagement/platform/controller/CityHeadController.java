package com.atharva.electricityservicemanagement.platform.controller;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.*;
import com.atharva.electricityservicemanagement.platform.dto.response.ConnectionRequestResponse;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.service.CityHeadService;
import com.atharva.electricityservicemanagement.platform.service.CustomerMeterConnectionRequestService;
import com.atharva.electricityservicemanagement.tenant.enums.MeterConnectionStatus;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/platform/city-head")
public class CityHeadController {
    private final CityHeadService cityHeadService;
    private final CustomerMeterConnectionRequestService customerMeterConnectionRequestService;

    @GetMapping
    public ResponseEntity<ApplicationResponse<PageResponse<CustomerMeterConnectionResponse>>>getCustomerMeterConnections(
            @RequestParam MeterConnectionStatus connectionStatus ,
            @RequestParam String username,
            @RequestParam Long areaId,
            @RequestParam String tenantId,
            @AuthenticationPrincipal PlatformUsers cityHead,

            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection

    ){
        ApplicationResponse<PageResponse<CustomerMeterConnectionResponse>>applicationResponse=new ApplicationResponse<>(
                cityHeadService.getCustomerMeterConnections(connectionStatus,username,areaId,tenantId,page,cityHead,size,name,sortDirection));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @GetMapping("/all")
    public ResponseEntity<ApplicationResponse<PageResponse<AllCustomerMeterConnectionResponse>>>getAllCustomerMeterConnections(
            @RequestParam MeterConnectionStatus connectionStatus,
            @RequestParam String cityName,
            @RequestParam String tenantId,
            @RequestParam int pageNo,
            @AuthenticationPrincipal PlatformUsers cityHead,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection

    ){
     ApplicationResponse<PageResponse<AllCustomerMeterConnectionResponse>>applicationResponse=new ApplicationResponse<>(
             cityHeadService.getAllCustomerMeterConnections(connectionStatus,cityName,tenantId,pageNo,cityHead,size,name,sortDirection));
     return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);

    }

    @GetMapping("/area")
    public ResponseEntity<ApplicationResponse<PageResponse<CustomerMeterConnectionResponseForArea>>>getAllCustomerMeterConnectionsOfArea(
            @RequestParam MeterConnectionStatus connectionStatus,
            @RequestParam String areaName,
            @RequestParam String tenantId,
            @RequestParam int pageNo,
            @AuthenticationPrincipal PlatformUsers cityHead,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection

    ){
        ApplicationResponse<PageResponse<CustomerMeterConnectionResponseForArea>>applicationResponse=new ApplicationResponse<>(
                cityHeadService.getCustomerMeterConnectionsOfArea(connectionStatus,areaName,tenantId,pageNo,cityHead,size,name,sortDirection));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }


    @PostMapping("/assign/technician")
    public ResponseEntity<ApplicationResponse<SingleResponse>>assignTechnicianToMeterConnection(
           @Valid @RequestBody CustomerMeterConnectionRequestDto customerMeterConnectionRequestDto,
            @AuthenticationPrincipal PlatformUsers cityHead){
        ApplicationResponse<SingleResponse>applicationResponse=new ApplicationResponse<>(customerMeterConnectionRequestService.createCustomerMeterConnectionRequest(customerMeterConnectionRequestDto,cityHead));
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationResponse);
    }

    @Operation(summary = "Send another technician",description = "Only until the meter is installed")
    @PatchMapping("/assign/technician")
    public ResponseEntity<ApplicationResponse<SingleResponse>> reassignTechnician(@Valid @RequestBody CustomerMeterConnectionRequestDto customerMeterConnectionRequestDto,@AuthenticationPrincipal PlatformUsers cityHead){
        return ResponseEntity.ok(new ApplicationResponse<>(customerMeterConnectionRequestService.reassignTechnician(customerMeterConnectionRequestDto,cityHead)));
    }

    @Operation(summary = "The installations this head assigned, with technician and status")
    @GetMapping("/assigned")
    public ResponseEntity<ApplicationResponse<PageResponse<ConnectionRequestResponse>>> getAssignedRequests(
            @AuthenticationPrincipal PlatformUsers cityHead,
            @RequestParam String tenantId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection
    ){
        return ResponseEntity.ok(new ApplicationResponse<>(customerMeterConnectionRequestService.getAssignedRequests(tenantId,page,size,name,sortDirection,cityHead)));
    }
}
