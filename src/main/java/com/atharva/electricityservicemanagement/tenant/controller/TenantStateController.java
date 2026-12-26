package com.atharva.electricityservicemanagement.tenant.controller;

import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.platform.dto.request.StateRequest;
import com.atharva.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.StateResponse;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.tenant.dto.request.TenantStateRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantStateResponse;
import com.atharva.electricityservicemanagement.tenant.service.TenantStateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/tenant/state")
public class TenantStateController {

    private final TenantStateService tenantStateService;
    @PostMapping
    public ResponseEntity<ApplicationResponse<SingleResponse>> addState(@Valid @RequestBody TenantStateRequest stateRequest){
        ApplicationResponse<SingleResponse>applicationResponse=new ApplicationResponse<>(tenantStateService.addState(stateRequest));
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationResponse);
    }

    @GetMapping("/page/{pageNo}")
    public ResponseEntity<ApplicationResponse<List<TenantStateResponse>>>getAllStates(@PathVariable int pageNo){
        ApplicationResponse<List<TenantStateResponse>>applicationResponse=new ApplicationResponse<>(tenantStateService.getAllStates(pageNo));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @GetMapping("/{stateId}")
    public ResponseEntity<ApplicationResponse<TenantStateResponse>>getState(@PathVariable Long stateId){
        ApplicationResponse<TenantStateResponse>applicationResponse=new ApplicationResponse<>(tenantStateService.getState(stateId));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

}
