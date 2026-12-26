package com.atharva.electricityservicemanagement.tenant.mappers;

import com.atharva.electricityservicemanagement.platform.enums.InvitationStatus;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantInvitationDetailsResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantStaffResponse;
import com.atharva.electricityservicemanagement.tenant.entity.TenantInvitation;
import com.atharva.electricityservicemanagement.tenant.entity.TenantUsers;
import com.atharva.electricityservicemanagement.tenant.enums.RoleType;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class TenantStaffMapper {

    public TenantStaffResponse staffResponse(TenantUsers user){
        return TenantStaffResponse.builder()
                .staffId(user.getId())
                .fullName(user.getFullName())
                .email(user.getUsername())
                .role(RoleType.getHighestPriorityRoleTenant(user.getRoles()))
                .enabled(user.isEnabled())
                .build();
    }

    //the code is a secret of the invited person, so it is not part of the response
    public TenantInvitationDetailsResponse invitationResponse(TenantInvitation invitation){
        boolean isExpired=invitation.getExpireAt().isBefore(Instant.now());
        return TenantInvitationDetailsResponse.builder()
                .invitationId(invitation.getId())
                .email(invitation.getEmail())
                .role(invitation.getRole())
                .status(isExpired ? InvitationStatus.EXPIRED : InvitationStatus.PENDING)
                .expireAt(invitation.getExpireAt())
                .invitedBy(invitation.getInvitedBy()==null ? null : invitation.getInvitedBy().getUsername())
                .build();
    }
}
