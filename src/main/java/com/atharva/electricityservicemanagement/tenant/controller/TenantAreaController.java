package com.atharva.electricityservicemanagement.tenant.controller;

import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.*;
import com.atharva.electricityservicemanagement.tenant.dto.request.TenantAreaRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantAreaResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantCityAreaResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantDistrictCityAreaResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantStateDistrictCityAreaResponse;
import com.atharva.electricityservicemanagement.tenant.service.TenantAreaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/tenant/area")
public class TenantAreaController {

    private final TenantAreaService tenantAreaService;


    @PostMapping
    public ResponseEntity<ApplicationResponse<SingleResponse>> addArea(@Valid @RequestBody TenantAreaRequest tenantAreaRequest){
        ApplicationResponse<SingleResponse>applicationResponse=new ApplicationResponse<>(tenantAreaService.addArea(tenantAreaRequest));
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationResponse);
    }

    @GetMapping("/{areaId}")
    public ResponseEntity<ApplicationResponse<TenantAreaResponse>>getArea(@PathVariable Long areaId){
        ApplicationResponse<TenantAreaResponse>applicationResponse=new ApplicationResponse<>(tenantAreaService.getArea(areaId));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }


    @GetMapping("/city/{cityId}/page/{pageNo}")
    public ResponseEntity<ApplicationResponse<TenantCityAreaResponse>>getAreaOfCity(@PathVariable Long cityId, @PathVariable int pageNo,@RequestParam(defaultValue = "5") int size){
        ApplicationResponse<TenantCityAreaResponse>applicationResponse=new ApplicationResponse<>(tenantAreaService.getAreaOfCity(cityId,pageNo,size));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @GetMapping("/district/{districtId}/page/{pageNo}")
    public ResponseEntity<ApplicationResponse<TenantDistrictCityAreaResponse>>getAreaOfDistrict(@PathVariable Long districtId, @PathVariable int pageNo,@RequestParam(defaultValue = "5") int size){
        ApplicationResponse<TenantDistrictCityAreaResponse>applicationResponse=new ApplicationResponse<>(tenantAreaService.getAreaOfDistrict(districtId,pageNo,size));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @GetMapping("/state/{stateId}/page/{pageNo}")
    public ResponseEntity<ApplicationResponse<TenantStateDistrictCityAreaResponse>>getAreaOfState(@PathVariable Long stateId, @PathVariable int pageNo,@RequestParam(defaultValue = "5") int size){
        ApplicationResponse<TenantStateDistrictCityAreaResponse>applicationResponse=new ApplicationResponse<>(tenantAreaService.getAreaOfState(stateId,pageNo,size));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }
    @GetMapping("/page/{pageNo}")
    public ResponseEntity<ApplicationResponse<List<TenantStateDistrictCityAreaResponse>>>getAreaOfAllState(@PathVariable int pageNo,@RequestParam(defaultValue = "5") int size){
        ApplicationResponse<List<TenantStateDistrictCityAreaResponse>>applicationResponse=new ApplicationResponse<>(tenantAreaService.getAreaOfAllState(pageNo,size));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

}
