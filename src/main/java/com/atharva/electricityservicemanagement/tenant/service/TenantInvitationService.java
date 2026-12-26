package com.atharva.electricityservicemanagement.tenant.service;

import com.atharva.electricityservicemanagement.common.config.TenantContext;
import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.exception.AlreadyExistException;
import com.atharva.electricityservicemanagement.common.exception.AuthenticationException;
import com.atharva.electricityservicemanagement.common.exception.AuthorizationException;
import com.atharva.electricityservicemanagement.common.util.EmailService;
import com.atharva.electricityservicemanagement.common.util.PageRequests;
import com.atharva.electricityservicemanagement.platform.dto.response.InvitationResponse;
import com.atharva.electricityservicemanagement.tenant.dto.request.TenantInvitationRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantInvitationDetailsResponse;
import com.atharva.electricityservicemanagement.tenant.entity.TenantInvitation;
import com.atharva.electricityservicemanagement.tenant.entity.TenantUsers;
import com.atharva.electricityservicemanagement.tenant.enums.RoleType;
import com.atharva.electricityservicemanagement.tenant.mappers.TenantStaffMapper;
import com.atharva.electricityservicemanagement.tenant.repository.TenantInvitationRepository;
import com.atharva.electricityservicemanagement.tenant.repository.TenantUserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.*;

@Service
@RequiredArgsConstructor
public class TenantInvitationService {
    private final TenantInvitationRepository tenantInvitationRepository;
    private final EmailService emailService;
    private final TenantUserRepository tenantUserRepository;
    private final TenantStaffMapper tenantStaffMapper;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Transactional
    public InvitationResponse sendInvitation(TenantInvitationRequest invitationRequest, TenantUsers tenantUser) {
        TenantUsers invitedBy=tenantUserRepository.findByUsername(tenantUser.getUsername())
                .orElseThrow(()->new AuthenticationException(USER_NOT_FOUND));

        RoleType highestRole=RoleType.getHighestPriorityRoleTenant(invitedBy.getRoles());

        if(!checkInviteAuthority(highestRole,invitationRequest.getRole())){
            throw new AuthorizationException(ACCESS_DENIED);
        }

        //a registered user could never use the invitation
        if(tenantUserRepository.existsByUsername(invitationRequest.getEmail())){
            throw new AlreadyExistException(USER_EXIST);
        }
        String code=UUID.randomUUID().toString();
        TenantInvitation tenantInvitation=TenantInvitation.builder()
                .email(invitationRequest.getEmail())
                .code(code)
                .invitedBy(invitedBy)
                .expireAt(Instant.now().plusSeconds(3000))
                .role(invitationRequest.getRole())
                .build();
        tenantInvitationRepository.save(tenantInvitation);

        //sent last: if sending fails, the exception rolls back the saved invitation
        emailService.sendEmail(invitationRequest.getEmail(),EMAIL_SUBJECT,
                String.format(EMAIL_TEXT_TENANT,frontendUrl+REGISTER_PATH_TENANT,code,TenantContext.getCurrentTenant()));

        return InvitationResponse.builder()
                .message(EMAIL_SENT)
                .build();
    }

    public PageResponse<TenantInvitationDetailsResponse> getInvitations(int page,int size,String name,String sortDirection) {
        Page<TenantInvitation> invitations=tenantInvitationRepository.findAll(PageRequests.of(page,size,name,sortDirection));
        List<TenantInvitationDetailsResponse> invitationResponses=invitations.getContent().stream()
                .map(tenantStaffMapper::invitationResponse)
                .toList();
        return new PageResponse<>(invitationResponses,page,size,invitations.getTotalElements(),invitations.getTotalPages(),invitations.isLast());
    }

    private boolean checkInviteAuthority(RoleType highestRole,RoleType invitedRole){
        return highestRole.getValue() < invitedRole.getValue();
    }
}
