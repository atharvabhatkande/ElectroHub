package com.atharva.electricityservicemanagement.platform.dto.response;

import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import lombok.*;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class StaffDetailsResponse {
    private Long staffId;
    private String fullName;
    private String email;
    private RoleType role;
    private boolean enabled;
    private List<LocationResponse> locations;
}
