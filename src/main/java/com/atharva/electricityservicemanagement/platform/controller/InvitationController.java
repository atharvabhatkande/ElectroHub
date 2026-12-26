package com.atharva.electricityservicemanagement.platform.controller;


import com.atharva.electricityservicemanagement.common.dto.request.InvitationRequest;
import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.InvitationDetailsResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.InvitationResponse;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.service.InvitationService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/platform/invite")
public class InvitationController {
    private final InvitationService invitationService;

    @PostMapping
    public ResponseEntity<ApplicationResponse<InvitationResponse>> sendInvitation(@Valid @RequestBody InvitationRequest invitationRequest, @AuthenticationPrincipal PlatformUsers invitedBy){
        ApplicationResponse<InvitationResponse>applicationResponse=new ApplicationResponse<>(invitationService.sendInvitation(invitationRequest,invitedBy));
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationResponse);
    }

    @Operation(summary = "List open invitations",description = "Status is PENDING or EXPIRED. An accepted invitation is deleted and is no longer listed")
    @GetMapping
    public ResponseEntity<ApplicationResponse<PageResponse<InvitationDetailsResponse>>> getInvitations(
            @AuthenticationPrincipal PlatformUsers platformUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection
    ){
        return ResponseEntity.ok(new ApplicationResponse<>(invitationService.getInvitations(page,size,name,sortDirection,platformUser)));
    }
}
