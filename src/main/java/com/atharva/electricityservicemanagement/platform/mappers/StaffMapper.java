package com.atharva.electricityservicemanagement.platform.mappers;

import com.atharva.electricityservicemanagement.common.dto.response.CurrentUserResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.LocationResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.StaffDetailsResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.StaffResponse;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class StaffMapper {

    public StaffResponse staffResponse(PlatformUsers user){
        return StaffResponse.builder()
                .staffId(user.getId())
                .fullName(user.getFullName())
                .email(user.getUsername())
                .role(RoleType.getHighestPriorityRole(user.getRoles()))
                .enabled(user.isEnabled())
                .build();
    }

    public StaffDetailsResponse staffDetailsResponse(PlatformUsers user,List<LocationResponse> locations){
        return StaffDetailsResponse.builder()
                .staffId(user.getId())
                .fullName(user.getFullName())
                .email(user.getUsername())
                .role(RoleType.getHighestPriorityRole(user.getRoles()))
                .enabled(user.isEnabled())
                .locations(locations)
                .build();
    }

    public CurrentUserResponse currentUserResponse(PlatformUsers user,List<LocationResponse> locations){
        return CurrentUserResponse.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getUsername())
                .role(RoleType.getHighestPriorityRole(user.getRoles()).name())
                .enabled(user.isEnabled())
                .locations(locations)
                .build();
    }
}
