package com.atharva.electricityservicemanagement.tenant.controller;

import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.atharva.electricityservicemanagement.tenant.dto.request.TenantDistrictRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantDistrictResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantStateDistrictResponse;
import com.atharva.electricityservicemanagement.tenant.service.TenantDistrictService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/tenant/district")
public class TenantDistrictController {
    private final TenantDistrictService tenantDistrictService;

    @PostMapping
    public ResponseEntity<ApplicationResponse<SingleResponse>> addDistrict(@Valid @RequestBody TenantDistrictRequest tenantDistrictRequest){
        ApplicationResponse<SingleResponse>applicationResponse=new ApplicationResponse<>(tenantDistrictService.addDistrict(tenantDistrictRequest));
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationResponse);
    }

    @GetMapping("/{districtId}")
    public ResponseEntity<ApplicationResponse<TenantDistrictResponse>>getDistrict(@PathVariable Long districtId){
        ApplicationResponse<TenantDistrictResponse>applicationResponse=new ApplicationResponse<>(tenantDistrictService.getDistrict(districtId));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @GetMapping("/state/{stateId}/page/{pageNo}")
    public ResponseEntity<ApplicationResponse<TenantStateDistrictResponse>>getAllDistrictsOfState(@PathVariable Long stateId ,@PathVariable int pageNo,@RequestParam(defaultValue = "5") int size){
        ApplicationResponse<TenantStateDistrictResponse>applicationResponse=new ApplicationResponse<>(tenantDistrictService.getALlDistrictsOfState(stateId,pageNo,size));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @GetMapping("/page/{pageNo}")
    public ResponseEntity<ApplicationResponse<List<TenantStateDistrictResponse>>>getAllDistrictsOfAllStates(@PathVariable int pageNo,@RequestParam(defaultValue = "5") int size){
        ApplicationResponse<List<TenantStateDistrictResponse>>applicationResponse=new ApplicationResponse<>(tenantDistrictService.getALlDistrictsOfAllStates(pageNo,size));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }



}
