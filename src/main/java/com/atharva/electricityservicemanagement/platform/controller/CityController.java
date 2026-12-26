package com.atharva.electricityservicemanagement.platform.controller;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.platform.dto.request.CityHeadAssignRequest;
import com.atharva.electricityservicemanagement.platform.dto.request.CityRequest;
import com.atharva.electricityservicemanagement.platform.dto.response.*;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.service.CityService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/platform/city")
@RequiredArgsConstructor
public class CityController {
    private final CityService cityService;

    @PostMapping
    public ResponseEntity<ApplicationResponse<SingleResponse>> addCity(@Valid @RequestBody CityRequest cityRequest, @AuthenticationPrincipal PlatformUsers districtHead){
        ApplicationResponse<SingleResponse>applicationResponse=new ApplicationResponse<>(cityService.addCity(cityRequest,districtHead));
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationResponse);
    }

    @GetMapping
    public ResponseEntity<ApplicationResponse<PageResponse<StateDistrictCityResponse>>>getAllCitiesOfALlStates(
            @AuthenticationPrincipal PlatformUsers platformUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection

    ){
        ApplicationResponse<PageResponse<StateDistrictCityResponse>>applicationResponse=new ApplicationResponse<>(cityService.getALlCityOfAllStates(page,size,name,sortDirection,platformUser));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @GetMapping("/state/{stateId}/page/{pageNo}")
    public ResponseEntity<ApplicationResponse<StateDistrictCityResponse>>getAllCityOfState(@PathVariable Long stateId ,@PathVariable int pageNo, @RequestParam(defaultValue = "5") int size,@AuthenticationPrincipal PlatformUsers platformUser){
        ApplicationResponse<StateDistrictCityResponse>applicationResponse=new ApplicationResponse<>(cityService.getALlCityOfState(stateId,pageNo,size,platformUser));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }


    @GetMapping("/district/{districtId}/page/{pageNo}")
    public ResponseEntity<ApplicationResponse<DistrictCityResponse>>getCitiesOfDistrict(@PathVariable Long districtId, @AuthenticationPrincipal PlatformUsers platformUser, @PathVariable int pageNo, @RequestParam(defaultValue = "5") int size){
        ApplicationResponse<DistrictCityResponse>applicationResponse=new ApplicationResponse<>(cityService.getCitiesOfDistrict(districtId,pageNo,size,platformUser));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @GetMapping("/{cityId}")
    public ResponseEntity<ApplicationResponse<CityResponse>>getCity(@PathVariable Long cityId, @AuthenticationPrincipal PlatformUsers platformUser){
        ApplicationResponse<CityResponse>applicationResponse=new ApplicationResponse<>(cityService.getCity(cityId,platformUser));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @PatchMapping("/{cityId}/assign/city-head")
    public ResponseEntity<ApplicationResponse<SingleResponse>>assignCityHead(@PathVariable Long cityId , @Valid @RequestBody CityHeadAssignRequest cityHeadAssignRequest, @AuthenticationPrincipal PlatformUsers districtHead){
        ApplicationResponse<SingleResponse>applicationResponse=new ApplicationResponse<>(cityService.assignCityHead(cityHeadAssignRequest,cityId,districtHead));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }



}
