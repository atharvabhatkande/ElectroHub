package com.atharva.electricityservicemanagement.tenant.dto.response;

import com.atharva.electricityservicemanagement.platform.enums.InvitationStatus;
import com.atharva.electricityservicemanagement.tenant.enums.RoleType;
import lombok.*;

import java.time.Instant;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TenantInvitationDetailsResponse {
    private Long invitationId;
    private String email;
    private RoleType role;
    private InvitationStatus status;
    private Instant expireAt;
    private String invitedBy;
}
