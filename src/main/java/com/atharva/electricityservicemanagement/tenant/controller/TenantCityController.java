package com.atharva.electricityservicemanagement.tenant.controller;

import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.atharva.electricityservicemanagement.tenant.dto.request.TenantCityRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantCityResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantDistrictCityResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantStateDistrictCityResponse;
import com.atharva.electricityservicemanagement.tenant.service.TenantCityService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/tenant/city")
@RequiredArgsConstructor
public class TenantCityController {

    private final TenantCityService tenantCityService;
    @PostMapping
    public ResponseEntity<ApplicationResponse<SingleResponse>> addCity(@Valid @RequestBody TenantCityRequest tenantCityRequest){
        ApplicationResponse<SingleResponse>applicationResponse=new ApplicationResponse<>(tenantCityService.addCity(tenantCityRequest));
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationResponse);
    }

    @GetMapping("/{cityId}")
    public ResponseEntity<ApplicationResponse<TenantCityResponse>>getCity(@PathVariable Long cityId){
        ApplicationResponse<TenantCityResponse>applicationResponse=new ApplicationResponse<>(tenantCityService.getCity(cityId));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @GetMapping("/district/{districtId}/page/{pageNo}")
    public ResponseEntity<ApplicationResponse<TenantDistrictCityResponse>>getCitiesOfDistrict(@PathVariable Long districtId, @PathVariable int pageNo,@RequestParam(defaultValue = "5") int size){
        ApplicationResponse<TenantDistrictCityResponse>applicationResponse=new ApplicationResponse<>(tenantCityService.getCitiesOfDistrict(districtId,pageNo,size));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @GetMapping("/state/{stateId}/page/{pageNo}")
    public ResponseEntity<ApplicationResponse<TenantStateDistrictCityResponse>>getAllCityOfState(@PathVariable Long stateId ,@PathVariable int pageNo,@RequestParam(defaultValue = "5") int size){
        ApplicationResponse<TenantStateDistrictCityResponse>applicationResponse=new ApplicationResponse<>(tenantCityService.getALlCityOfState(stateId,pageNo,size));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @GetMapping("/page/{pageNo}")
    public ResponseEntity<ApplicationResponse<List<TenantStateDistrictCityResponse>>>getAllCitiesOfALlStates(@PathVariable int pageNo,@RequestParam(defaultValue = "5") int size){
        ApplicationResponse<List<TenantStateDistrictCityResponse>>applicationResponse=new ApplicationResponse<>(tenantCityService.getALlCityOfAllStates(pageNo,size));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }
}
