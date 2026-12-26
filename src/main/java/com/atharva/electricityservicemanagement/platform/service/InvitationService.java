package com.atharva.electricityservicemanagement.platform.service;

import com.atharva.electricityservicemanagement.common.config.TenantSchemaResolver;
import com.atharva.electricityservicemanagement.common.dto.request.InvitationRequest;
import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.exception.AlreadyExistException;
import com.atharva.electricityservicemanagement.common.exception.AuthenticationException;
import com.atharva.electricityservicemanagement.common.exception.AuthorizationException;
import com.atharva.electricityservicemanagement.common.exception.ForbiddenException;
import com.atharva.electricityservicemanagement.common.util.EmailService;
import com.atharva.electricityservicemanagement.common.util.PageRequests;
import com.atharva.electricityservicemanagement.platform.dto.response.InvitationDetailsResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.InvitationResponse;
import com.atharva.electricityservicemanagement.platform.entity.City;
import com.atharva.electricityservicemanagement.platform.entity.District;
import com.atharva.electricityservicemanagement.platform.entity.Invitation;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.State;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import com.atharva.electricityservicemanagement.platform.mappers.InvitationMapper;
import com.atharva.electricityservicemanagement.platform.repository.InvitationRepository;
import com.atharva.electricityservicemanagement.platform.repository.PlatformUserRepository;
import com.atharva.electricityservicemanagement.platform.repository.TenantRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.*;
import static com.atharva.electricityservicemanagement.platform.enums.RoleType.getHighestPriorityRole;

@Service
@RequiredArgsConstructor
public class InvitationService {
    private final InvitationRepository invitationRepository;
    private final PlatformUserRepository platformUserRepository;
    private final TenantRepository tenantRepository;
    private final TenantSchemaResolver tenantSchemaResolver;
    private final EmailService emailService;
    private final InvitationMapper invitationMapper;
    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Transactional
    public InvitationResponse sendInvitation( InvitationRequest invitationRequest, PlatformUsers platformUser) {
        return saveAndSend(Invitation.builder()
                .email(invitationRequest.getEmail())
                .role(invitationRequest.getRole())
                .tenantId(invitationRequest.getTenantId())
                .build(), platformUser);
    }

    //the next three remember the new location, so AuthService can link the head to it when they register
    @Transactional
    public void inviteStateHead(String email,State state,PlatformUsers platformUser) {
        saveAndSend(Invitation.builder().email(email).role(RoleType.STATE_HEAD).state(state).build(),platformUser);
    }

    @Transactional
    public void inviteDistrictHead(String email,District district,PlatformUsers platformUser) {
        saveAndSend(Invitation.builder().email(email).role(RoleType.DISTRICT_HEAD).district(district).build(),platformUser);
    }

    @Transactional
    public void inviteCityHead(String email,City city,PlatformUsers platformUser) {
        saveAndSend(Invitation.builder().email(email).role(RoleType.CITY_HEAD).city(city).build(),platformUser);
    }

    //management sees every open invitation, everybody else only the ones they sent
    public PageResponse<InvitationDetailsResponse> getInvitations(int page,int size,String name,String sortDirection,PlatformUsers platformUser) {
        Pageable pageable=PageRequests.of(page,size,name,sortDirection);
        RoleType highestRole=getHighestPriorityRole(platformUser.getRoles());
        boolean isManagement=highestRole==RoleType.SUPER_ADMIN || highestRole==RoleType.MANAGEMENT;
        Page<Invitation> invitations=isManagement
                ? invitationRepository.findAll(pageable)
                : invitationRepository.findByInvitedBy_Id(platformUser.getId(),pageable);
        List<InvitationDetailsResponse> invitationResponses=invitations.getContent().stream()
                .map(invitationMapper::toDto)
                .toList();
        return new PageResponse<>(invitationResponses,page,size,invitations.getTotalElements(),invitations.getTotalPages(),invitations.isLast());
    }

    private InvitationResponse saveAndSend(Invitation invitation,PlatformUsers platformUser) {
        PlatformUsers invitedBy=platformUserRepository.findByUsername(platformUser.getUsername())
                .orElseThrow(()->new AuthenticationException(USER_NOT_FOUND));
        RoleType highestRole=getHighestPriorityRole(invitedBy.getRoles());
        if(!checkInviteAuthority(highestRole,invitation.getRole())){
            throw new AuthorizationException(ACCESS_DENIED);
        }

        boolean isPocInvitation=invitation.getRole()==RoleType.POC;
        if(isPocInvitation){
            verifyTenantForPoc(invitation.getTenantId(),highestRole,invitedBy);
        }else{
            //only a POC invitation belongs to a tenant
            invitation.setTenantId(null);
            //a registered user could never use the invitation
            if(platformUserRepository.existsByUsername(invitation.getEmail())){
                throw new AlreadyExistException(USER_EXIST);
            }
        }

        String code=UUID.randomUUID().toString();
        invitation.setCode(code);
        invitation.setExpireAt(Instant.now().plusSeconds(3000));
        invitation.setInvitedBy(invitedBy);
        invitationRepository.save(invitation);

        //sent last: if sending fails, the exception rolls back the saved invitation
        String text=isPocInvitation
                ? String.format(EMAIL_TEXT_TENANT,frontendUrl+REGISTER_PATH_POC,code,invitation.getTenantId())
                : String.format(EMAIL_TEXT,frontendUrl+REGISTER_PATH_PLATFORM,code);
        emailService.sendEmail(invitation.getEmail(),EMAIL_SUBJECT,text);
        return InvitationResponse.builder()
                .message(EMAIL_SENT)
                .build();
    }

    private boolean checkInviteAuthority(RoleType highestRole,RoleType invitedRole){
        if(highestRole==null){
            return false;
        }
        //a POC controls a whole tenant, so only sales and above may invite one
        if(invitedRole==RoleType.POC){
            return highestRole.getValue() <= RoleType.SALES.getValue();
        }
        //field staff are hired by the city head, a CRM agent only adds customers
        if(highestRole==RoleType.CRM_AGENT){
            return invitedRole==RoleType.CUSTOMER;
        }
        return highestRole.getValue() < invitedRole.getValue();
    }

    private void verifyTenantForPoc(String tenantId,RoleType highestRole,PlatformUsers invitedBy){
        if(tenantId==null || tenantId.isBlank()){
            throw new ForbiddenException(POC_TENANT_REQUIRED);
        }
        //throws an exception if the tenant does not exist or is inactive
        tenantSchemaResolver.getTenantSchema(tenantId);
        if(highestRole==RoleType.SALES && !tenantRepository.isTenantOfSalesUser(tenantId,invitedBy.getId())){
            throw new AuthorizationException(ACCESS_DENIED);
        }
    }
}
