package com.atharva.electricityservicemanagement.platform.controller;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.platform.dto.request.StateHeadAssignRequest;
import com.atharva.electricityservicemanagement.platform.dto.request.StateRequest;
import com.atharva.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.StateResponse;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.service.StateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;


@RestController
@RequiredArgsConstructor
@RequestMapping("/platform/state")
public class StateController {
    private final StateService stateService;

    @PostMapping
    public ResponseEntity<ApplicationResponse<SingleResponse>>addState(@Valid @RequestBody StateRequest stateRequest, @AuthenticationPrincipal PlatformUsers invitedBy){
        ApplicationResponse<SingleResponse>applicationResponse=new ApplicationResponse<>(stateService.addState(stateRequest,invitedBy));
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationResponse);
    }

    @GetMapping
    public ResponseEntity<ApplicationResponse<PageResponse<StateResponse>>>getAllStates(
            @AuthenticationPrincipal PlatformUsers platformUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection

    ){
        ApplicationResponse<PageResponse<StateResponse>>applicationResponse=new ApplicationResponse<>(stateService.getALlStates(page,size,name,sortDirection,platformUser));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @GetMapping("/{stateId}")
    public ResponseEntity<ApplicationResponse<StateResponse>>getState(@PathVariable Long stateId,@AuthenticationPrincipal PlatformUsers platformUser){
        ApplicationResponse<StateResponse>applicationResponse=new ApplicationResponse<>(stateService.getState(stateId,platformUser));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @PatchMapping("/{stateId}/assign/state-head")
    public ResponseEntity<ApplicationResponse<SingleResponse>>assignStateHead(@PathVariable Long stateId , @Valid @RequestBody StateHeadAssignRequest stateHeadAssignRequest){
        ApplicationResponse<SingleResponse>applicationResponse=new ApplicationResponse<>(stateService.assignStateHead(stateHeadAssignRequest,stateId));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }


}
