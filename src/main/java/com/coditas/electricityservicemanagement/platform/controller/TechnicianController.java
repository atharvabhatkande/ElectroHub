package com.coditas.electricityservicemanagement.platform.controller;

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
    public ResponseEntity<ApplicationResponse<List<CustomerDetailsForInstallation>>>getMetersAssigned(@PathVariable Long technicianId, @AuthenticationPrincipal PlatformUsers technician, @RequestParam String tenantId){

        ApplicationResponse<List<CustomerDetailsForInstallation>>applicationResponse=new ApplicationResponse<>(technicianService.getMetersAssigned(technicianId,technician,tenantId));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @PostMapping("/install-meter/connection/{customerMeterConnectionRequestId}")
    public ResponseEntity<ApplicationResponse<SingleResponse>>installMeter(@PathVariable Long customerMeterConnectionRequestId, @AuthenticationPrincipal PlatformUsers technician, @RequestParam String tenantId){
        ApplicationResponse<SingleResponse>applicationResponse=new ApplicationResponse<>(technicianService.installMeter(customerMeterConnectionRequestId,technician,tenantId));
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationResponse);
    }

}
