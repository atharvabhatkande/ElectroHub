package com.atharva.electricityservicemanagement.platform.controller;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerDetailsForInstallation;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.service.TechnicianService;
import com.atharva.electricityservicemanagement.tenant.dto.request.ComplaintWorkRequest;
import com.atharva.electricityservicemanagement.tenant.dto.request.MeterInstallationRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.ComplaintWorkResponse;
import com.atharva.electricityservicemanagement.tenant.enums.ComplaintStatus;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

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

    @Operation(summary = "Install the meter of an own request",description = "Creates the meter with its initial reading and completes the request")
    @PostMapping("/install-meter/connection/{customerMeterConnectionRequestId}")
    public ResponseEntity<ApplicationResponse<SingleResponse>>installMeter(@PathVariable Long customerMeterConnectionRequestId, @AuthenticationPrincipal PlatformUsers technician, @RequestParam String tenantId, @Valid @RequestBody MeterInstallationRequest meterInstallationRequest){
        ApplicationResponse<SingleResponse>applicationResponse=new ApplicationResponse<>(technicianService.installMeter(customerMeterConnectionRequestId,technician,tenantId,meterInstallationRequest));
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationResponse);
    }

    @Operation(summary = "The complaints assigned to the logged-in technician",description = "Sort by id or createdAt")
    @GetMapping("/complaints")
    public ResponseEntity<ApplicationResponse<PageResponse<ComplaintWorkResponse>>> getComplaints(
            @RequestParam String tenantId,
            @AuthenticationPrincipal PlatformUsers technician,
            @RequestParam(required = false) ComplaintStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection
    ){
        return ResponseEntity.ok(new ApplicationResponse<>(technicianService.getComplaints(tenantId,technician,status,page,size,name,sortDirection)));
    }

    @Operation(summary = "Start or finish the work on an own complaint",description = "Status is IN_PROGRESS or FIXED")
    @PatchMapping("/complaints/{complaintId}")
    public ResponseEntity<ApplicationResponse<SingleResponse>> updateComplaint(@PathVariable Long complaintId,@RequestParam String tenantId,@Valid @RequestBody ComplaintWorkRequest complaintWorkRequest,@AuthenticationPrincipal PlatformUsers technician){
        return ResponseEntity.ok(new ApplicationResponse<>(technicianService.updateComplaint(tenantId,complaintId,technician,complaintWorkRequest)));
    }
}
