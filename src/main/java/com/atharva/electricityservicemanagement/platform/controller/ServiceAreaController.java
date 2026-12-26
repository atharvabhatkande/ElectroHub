package com.atharva.electricityservicemanagement.platform.controller;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.platform.dto.request.ServiceAreaRequest;
import com.atharva.electricityservicemanagement.platform.dto.response.*;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.enums.ServiceType;
import com.atharva.electricityservicemanagement.platform.service.ServiceAreaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;


@RestController
@RequiredArgsConstructor
@RequestMapping("/platform/service-area")
public class ServiceAreaController {
    private final ServiceAreaService serviceAreaService;

    @PostMapping
    public ResponseEntity<ApplicationResponse<SingleResponse>> addServiceArea(@Valid @RequestBody ServiceAreaRequest serviceAreaRequest, @AuthenticationPrincipal PlatformUsers cityHead){
        ApplicationResponse<SingleResponse>applicationResponse=new ApplicationResponse<>(serviceAreaService.addServiceArea(serviceAreaRequest,cityHead));
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationResponse);
    }


    @GetMapping("/{serviceAreaId}")
    public ResponseEntity<ApplicationResponse<ServiceAreaResponse>> getServiceArea(@PathVariable Long serviceAreaId,@AuthenticationPrincipal PlatformUsers platformUser){
        ApplicationResponse<ServiceAreaResponse>applicationResponse=new ApplicationResponse<>(serviceAreaService.getServiceArea(serviceAreaId,platformUser));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @GetMapping("/city/{cityId}/page/{pageNo}")
    public ResponseEntity<ApplicationResponse<CityServiceAreaResponse>> getServiceAreaOfCity(@PathVariable Long cityId,@AuthenticationPrincipal PlatformUsers platformUser,@PathVariable int pageNo, @RequestParam(defaultValue = "5") int size){
        ApplicationResponse<CityServiceAreaResponse>applicationResponse=new ApplicationResponse<>(serviceAreaService.getServiceAreaOfCity(cityId,platformUser,pageNo,size));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @GetMapping("/district/{districtId}/page/{pageNo}")
    public ResponseEntity<ApplicationResponse<DistrictCityServiceAreaResponse>> getServiceAreaOfDistrict(@PathVariable Long districtId, @AuthenticationPrincipal PlatformUsers platformUser, @PathVariable int pageNo, @RequestParam(defaultValue = "5") int size){
        ApplicationResponse<DistrictCityServiceAreaResponse>applicationResponse=new ApplicationResponse<>(serviceAreaService.getServiceAreaOfDistrict(districtId,platformUser,pageNo,size));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @GetMapping("/state/{stateId}/page/{pageNo}")
    public ResponseEntity<ApplicationResponse<StateDistrictCityServiceAreaResponse>> getServiceAreaOfState(@PathVariable Long stateId, @AuthenticationPrincipal PlatformUsers platformUser, @PathVariable int pageNo, @RequestParam(defaultValue = "5") int size){
        ApplicationResponse<StateDistrictCityServiceAreaResponse>applicationResponse=new ApplicationResponse<>(serviceAreaService.getServiceAreaOfState(stateId,platformUser,pageNo,size));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @GetMapping
    public ResponseEntity<ApplicationResponse<PageResponse<StateDistrictCityServiceAreaResponse>>> getServiceAreaOfAllState(
            @AuthenticationPrincipal PlatformUsers platformUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection
    ){
        ApplicationResponse<PageResponse<StateDistrictCityServiceAreaResponse>>applicationResponse=new ApplicationResponse<>(serviceAreaService.getServiceAreaOfAllState(page,size,name,sortDirection,platformUser));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @GetMapping("/employee/{serviceType}/area/{areaId}")
    public ResponseEntity<ApplicationResponse<PageResponse<EmployeeServiceAreaResponse>>>getEmployeeOfServiceArea(
            @AuthenticationPrincipal PlatformUsers platformUser,
            @PathVariable ServiceType serviceType,
            @PathVariable Long areaId,

            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection
            ){
        ApplicationResponse<PageResponse<EmployeeServiceAreaResponse>>applicationResponse=new ApplicationResponse<>(serviceAreaService.getEmployeeOfServiceArea(serviceType,areaId,page,size,name,sortDirection,platformUser));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

}
