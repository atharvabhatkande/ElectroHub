package com.atharva.electricityservicemanagement.platform.dto.response;

import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class StaffResponse {
    private Long staffId;
    private String fullName;
    private String email;
    //the most senior role of the user
    private RoleType role;
    private boolean enabled;
}
