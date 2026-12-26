package com.atharva.electricityservicemanagement.platform.dto.request;

import jakarta.validation.constraints.Pattern;
import lombok.*;

import static com.atharva.electricityservicemanagement.platform.constants.TenantConstants.PROVIDER_NAME_INVALID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TenantUpdateRequest {
    @Pattern(regexp = "[A-Za-z][A-Za-z0-9 ]{1,49}",message = PROVIDER_NAME_INVALID)
    private String providerName;
    private Boolean isActive;

}
