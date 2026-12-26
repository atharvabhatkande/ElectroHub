package com.atharva.electricityservicemanagement.platform.controller;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.platform.dto.request.DistrictHeadAssignRequest;
import com.atharva.electricityservicemanagement.platform.dto.request.DistrictRequest;
import com.atharva.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.DistrictResponse;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.service.DistrictService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;


@RestController
@RequiredArgsConstructor
@RequestMapping("/platform/district")
public class DistrictController {

    private final DistrictService districtService;
    @PostMapping
    public ResponseEntity<ApplicationResponse<SingleResponse>> addDistrict(@Valid @RequestBody DistrictRequest districtRequest, @AuthenticationPrincipal PlatformUsers stateHead){
        ApplicationResponse<SingleResponse>applicationResponse=new ApplicationResponse<>(districtService.addDistrict(districtRequest,stateHead));
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationResponse);
    }

    @GetMapping
    public ResponseEntity<ApplicationResponse<PageResponse<DistrictResponse>>>getAllDistricts(
            @AuthenticationPrincipal PlatformUsers platformUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection
    ){
        ApplicationResponse<PageResponse<DistrictResponse>>applicationResponse=new ApplicationResponse<>(districtService.getALlDistricts(page,size,name,sortDirection,platformUser));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @GetMapping("/state/{stateId}")
    public ResponseEntity<ApplicationResponse<PageResponse<DistrictResponse>>>getAllDistrictsOfState(
            @PathVariable Long stateId ,
            @AuthenticationPrincipal PlatformUsers platformUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection
            ){
        ApplicationResponse<PageResponse<DistrictResponse>>applicationResponse=new ApplicationResponse<>(districtService.getALlDistrictsOfState(stateId,page,platformUser,size,name,sortDirection));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @GetMapping("/{districtId}")
    public ResponseEntity<ApplicationResponse<DistrictResponse>>getDistrict(@PathVariable Long districtId,@AuthenticationPrincipal PlatformUsers platformUser){
        ApplicationResponse<DistrictResponse>applicationResponse=new ApplicationResponse<>(districtService.getDistrict(districtId,platformUser));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @PatchMapping("/{districtId}/assign/district-head")
    public ResponseEntity<ApplicationResponse<SingleResponse>>assignDistrictHead(@PathVariable Long districtId , @Valid @RequestBody DistrictHeadAssignRequest districtHeadAssignRequest, @AuthenticationPrincipal PlatformUsers stateHead){
        ApplicationResponse<SingleResponse>applicationResponse=new ApplicationResponse<>(districtService.assignDistrictHead(districtHeadAssignRequest,districtId,stateHead));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

}
