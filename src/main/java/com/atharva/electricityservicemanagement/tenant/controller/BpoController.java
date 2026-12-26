package com.atharva.electricityservicemanagement.tenant.controller;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.atharva.electricityservicemanagement.tenant.dto.request.BpoRequest;
import com.atharva.electricityservicemanagement.tenant.dto.request.BpoStaffRequest;
import com.atharva.electricityservicemanagement.tenant.dto.request.BpoUpdateRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.BpoResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.BpoStaffResponse;
import com.atharva.electricityservicemanagement.tenant.service.BpoService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/tenant/bpo")
public class BpoController {
    private final BpoService bpoService;

    @Operation(summary = "Create the call centre of a state",description = "One per state")
    @PostMapping
    public ResponseEntity<ApplicationResponse<SingleResponse>> addBpo(@Valid @RequestBody BpoRequest bpoRequest){
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApplicationResponse<>(bpoService.addBpo(bpoRequest)));
    }

    @GetMapping
    public ResponseEntity<ApplicationResponse<PageResponse<BpoResponse>>> getBpos(@RequestParam(defaultValue = "0") int page,@RequestParam(defaultValue = "5") int size){
        return ResponseEntity.ok(new ApplicationResponse<>(bpoService.getBpos(page,size)));
    }

    @Operation(summary = "Rename, close or open a call centre")
    @PatchMapping("/{bpoId}")
    public ResponseEntity<ApplicationResponse<BpoResponse>> updateBpo(@PathVariable Long bpoId,@Valid @RequestBody BpoUpdateRequest bpoUpdateRequest){
        return ResponseEntity.ok(new ApplicationResponse<>(bpoService.updateBpo(bpoId,bpoUpdateRequest)));
    }

    @Operation(summary = "The staff of a call centre with their areas")
    @GetMapping("/{bpoId}/staff")
    public ResponseEntity<ApplicationResponse<List<BpoStaffResponse>>> getStaff(@PathVariable Long bpoId){
        return ResponseEntity.ok(new ApplicationResponse<>(bpoService.getStaff(bpoId)));
    }

    @Operation(summary = "Set the areas of a staff member",description = "Replaces the earlier list. An empty list removes the person. Only for PERSONNEL, MANAGER and HIGHER_MANAGER")
    @PutMapping("/{bpoId}/staff/{staffId}")
    public ResponseEntity<ApplicationResponse<SingleResponse>> assignAreas(@PathVariable Long bpoId,@PathVariable Long staffId,@Valid @RequestBody BpoStaffRequest bpoStaffRequest){
        return ResponseEntity.ok(new ApplicationResponse<>(bpoService.assignAreas(bpoId,staffId,bpoStaffRequest.getAreaIds())));
    }
}
