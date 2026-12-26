package com.atharva.electricityservicemanagement.platform.controller;

import com.atharva.electricityservicemanagement.common.dto.request.AccountStatusRequest;
import com.atharva.electricityservicemanagement.common.dto.request.NameUpdateRequest;
import com.atharva.electricityservicemanagement.common.dto.response.CurrentUserResponse;
import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.StaffDetailsResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.StaffResponse;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import com.atharva.electricityservicemanagement.platform.service.StaffService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/platform")
public class StaffController {
    private final StaffService staffService;

    @Operation(summary = "The logged-in platform user, with role and assigned locations")
    @GetMapping("/me")
    public ResponseEntity<ApplicationResponse<CurrentUserResponse>> getCurrentUser(@AuthenticationPrincipal PlatformUsers platformUser){
        return ResponseEntity.ok(new ApplicationResponse<>(staffService.getCurrentUser(platformUser)));
    }

    @Operation(summary = "List staff",description = "Management sees all staff, a head only the staff of their own locations. All filters are optional. Sort by id or username")
    @GetMapping("/staff")
    public ResponseEntity<ApplicationResponse<PageResponse<StaffResponse>>> getStaff(
            @AuthenticationPrincipal PlatformUsers platformUser,
            @RequestParam(required = false) RoleType role,
            @RequestParam(required = false) Long stateId,
            @RequestParam(required = false) Long districtId,
            @RequestParam(required = false) Long cityId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection
    ){
        return ResponseEntity.ok(new ApplicationResponse<>(
                staffService.getStaff(role,stateId,districtId,cityId,page,size,name,sortDirection,platformUser)));
    }

    @Operation(summary = "One staff member with their assigned locations")
    @GetMapping("/staff/{staffId}")
    public ResponseEntity<ApplicationResponse<StaffDetailsResponse>> getStaffMember(@PathVariable Long staffId,@AuthenticationPrincipal PlatformUsers platformUser){
        return ResponseEntity.ok(new ApplicationResponse<>(staffService.getStaffMember(staffId,platformUser)));
    }

    @Operation(summary = "Change the own name")
    @PatchMapping("/me")
    public ResponseEntity<ApplicationResponse<CurrentUserResponse>> updateName(@Valid @RequestBody NameUpdateRequest nameUpdateRequest,@AuthenticationPrincipal PlatformUsers platformUser){
        return ResponseEntity.ok(new ApplicationResponse<>(staffService.updateName(nameUpdateRequest,platformUser)));
    }

    @Operation(summary = "Enable or disable a staff account",description = "Management only, and only for less senior staff")
    @PatchMapping("/staff/{staffId}/status")
    public ResponseEntity<ApplicationResponse<StaffResponse>> changeAccountStatus(@PathVariable Long staffId,@Valid @RequestBody AccountStatusRequest accountStatusRequest,@AuthenticationPrincipal PlatformUsers platformUser){
        return ResponseEntity.ok(new ApplicationResponse<>(staffService.changeAccountStatus(staffId,accountStatusRequest,platformUser)));
    }
}
