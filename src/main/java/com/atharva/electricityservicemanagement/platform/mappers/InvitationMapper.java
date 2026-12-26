package com.atharva.electricityservicemanagement.platform.mappers;

import com.atharva.electricityservicemanagement.platform.dto.response.InvitationDetailsResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.LocationResponse;
import com.atharva.electricityservicemanagement.platform.entity.Invitation;
import com.atharva.electricityservicemanagement.platform.enums.InvitationStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@RequiredArgsConstructor
public class InvitationMapper {
    private final LocationMapper locationMapper;

    //the code is left out on purpose, only the invited person may know it
    public InvitationDetailsResponse toDto(Invitation invitation){
        boolean isExpired=invitation.getExpireAt().isBefore(Instant.now());
        return InvitationDetailsResponse.builder()
                .invitationId(invitation.getId())
                .email(invitation.getEmail())
                .role(invitation.getRole())
                .status(isExpired ? InvitationStatus.EXPIRED : InvitationStatus.PENDING)
                .expireAt(invitation.getExpireAt())
                .invitedBy(invitation.getInvitedBy()==null ? null : invitation.getInvitedBy().getUsername())
                .tenantId(invitation.getTenantId())
                .location(getLocation(invitation))
                .build();
    }

    private LocationResponse getLocation(Invitation invitation){
        if(invitation.getState()!=null){
            return locationMapper.toDto(invitation.getState());
        }
        if(invitation.getDistrict()!=null){
            return locationMapper.toDto(invitation.getDistrict());
        }
        if(invitation.getCity()!=null){
            return locationMapper.toDto(invitation.getCity());
        }
        return null;
    }
}
