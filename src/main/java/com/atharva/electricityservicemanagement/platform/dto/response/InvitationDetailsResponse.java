package com.atharva.electricityservicemanagement.platform.dto.response;

import com.atharva.electricityservicemanagement.platform.enums.InvitationStatus;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import lombok.*;

import java.time.Instant;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class InvitationDetailsResponse {
    private Long invitationId;
    private String email;
    private RoleType role;
    private InvitationStatus status;
    private Instant expireAt;
    private String invitedBy;
    //only for a POC invitation
    private String tenantId;
    //only for the invitation of a new state, district or city head
    private LocationResponse location;
}
