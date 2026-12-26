package com.atharva.electricityservicemanagement.tenant.controller;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.atharva.electricityservicemanagement.tenant.dto.request.ComplaintAssignRequest;
import com.atharva.electricityservicemanagement.tenant.dto.request.ComplaintResolveRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.ComplaintDetailsResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.ComplaintResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.TechnicianResponse;
import com.atharva.electricityservicemanagement.tenant.entity.TenantUsers;
import com.atharva.electricityservicemanagement.tenant.enums.ComplaintStatus;
import com.atharva.electricityservicemanagement.tenant.enums.RoleType;
import com.atharva.electricityservicemanagement.tenant.service.ComplaintService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

//for the staff of the provider. Customers use MasterCustomerController, technicians use TechnicianController
@RestController
@RequiredArgsConstructor
@RequestMapping("/tenant/complaint")
public class ComplaintController {
    private final ComplaintService complaintService;

    @Operation(summary = "List complaints of the own provider",description = "Call centre staff see only their assigned areas. All filters are optional. handlerRole is the level that must solve the complaint. Sort by id or createdAt")
    @GetMapping
    public ResponseEntity<ApplicationResponse<PageResponse<ComplaintResponse>>> getComplaints(
            @AuthenticationPrincipal TenantUsers staff,
            @RequestParam(required = false) ComplaintStatus status,
            @RequestParam(required = false) RoleType handlerRole,
            @RequestParam(required = false) Long customerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection
    ){
        return ResponseEntity.ok(new ApplicationResponse<>(complaintService.getComplaints(staff,status,handlerRole,customerId,page,size,name,sortDirection)));
    }

    @Operation(summary = "One complaint with address and assignment history")
    @GetMapping("/{complaintId}")
    public ResponseEntity<ApplicationResponse<ComplaintDetailsResponse>> getComplaint(@PathVariable Long complaintId,@AuthenticationPrincipal TenantUsers staff){
        return ResponseEntity.ok(new ApplicationResponse<>(complaintService.getComplaint(complaintId,staff)));
    }

    @Operation(summary = "Active technicians who work in the area of the complaint")
    @GetMapping("/{complaintId}/technicians")
    public ResponseEntity<ApplicationResponse<List<TechnicianResponse>>> getAvailableTechnicians(@PathVariable Long complaintId,@AuthenticationPrincipal TenantUsers staff){
        return ResponseEntity.ok(new ApplicationResponse<>(complaintService.getAvailableTechnicians(complaintId,staff)));
    }

    @Operation(summary = "Send a technician, or another one")
    @PostMapping("/{complaintId}/assign")
    public ResponseEntity<ApplicationResponse<SingleResponse>> assignTechnician(@PathVariable Long complaintId,@Valid @RequestBody ComplaintAssignRequest complaintAssignRequest,@AuthenticationPrincipal TenantUsers staff){
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApplicationResponse<>(complaintService.assignTechnician(complaintId,complaintAssignRequest.getTechnicianId(),staff)));
    }

    @Operation(summary = "Give a new or fixed complaint to the next level",description = "PERSONNEL to MANAGER, then to HIGHER_MANAGER")
    @PatchMapping("/{complaintId}/escalate")
    public ResponseEntity<ApplicationResponse<SingleResponse>> escalate(@PathVariable Long complaintId,@AuthenticationPrincipal TenantUsers staff){
        return ResponseEntity.ok(new ApplicationResponse<>(complaintService.escalate(complaintId,staff)));
    }

    @Operation(summary = "Close a fixed complaint after the customer confirmed it")
    @PatchMapping("/{complaintId}/resolve")
    public ResponseEntity<ApplicationResponse<SingleResponse>> resolve(@PathVariable Long complaintId,@Valid @RequestBody ComplaintResolveRequest complaintResolveRequest,@AuthenticationPrincipal TenantUsers staff){
        return ResponseEntity.ok(new ApplicationResponse<>(complaintService.resolve(complaintId,complaintResolveRequest.getResolutionNote(),staff)));
    }
}
