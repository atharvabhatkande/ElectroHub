package com.coditas.electricityservicemanagement.platform.controller;

import com.coditas.electricityservicemanagement.common.dto.response.PageResponse;
import com.coditas.electricityservicemanagement.common.dto.response.SingleResponse;
import com.coditas.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.coditas.electricityservicemanagement.platform.dto.response.CustomerDetailsForInstallation;
import com.coditas.electricityservicemanagement.platform.entity.PlatformUsers;
import com.coditas.electricityservicemanagement.platform.service.TechnicianService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/platform/technician")
public class TechnicianController {

    private final TechnicianService technicianService;

    @GetMapping("/{technicianId}")
    public ResponseEntity<ApplicationResponse<PageResponse<CustomerDetailsForInstallation>>>getMetersAssigned(
            @PathVariable Long technicianId,
            @AuthenticationPrincipal PlatformUsers technician,
            @RequestParam String tenantId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection

            ){

        ApplicationResponse<PageResponse<CustomerDetailsForInstallation>>applicationResponse=new ApplicationResponse<>(technicianService.getMetersAssigned(technicianId,technician,tenantId,page,size,name,sortDirection));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @PostMapping("/install-meter/connection/{customerMeterConnectionRequestId}")
    public ResponseEntity<ApplicationResponse<SingleResponse>>installMeter(@PathVariable Long customerMeterConnectionRequestId, @AuthenticationPrincipal PlatformUsers technician, @RequestParam String tenantId){
        ApplicationResponse<SingleResponse>applicationResponse=new ApplicationResponse<>(technicianService.installMeter(customerMeterConnectionRequestId,technician,tenantId));
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationResponse);
    }

}
