package com.atharva.electricityservicemanagement.common.dto.response;

import com.atharva.electricityservicemanagement.platform.dto.response.LocationResponse;
import lombok.*;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CurrentUserResponse {
    private Long id;
    //empty for users who registered before names were stored
    private String fullName;
    private String email;
    //a platform role or a tenant role
    private String role;
    private boolean enabled;
    //only for tenant users
    private String tenantId;
    private String providerName;
    //only for platform staff who are linked to a location, and the areas of call centre staff
    private List<LocationResponse> locations;
}
