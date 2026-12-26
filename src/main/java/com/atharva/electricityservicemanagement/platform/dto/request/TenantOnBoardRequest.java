package com.atharva.electricityservicemanagement.platform.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.*;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.EMAIL;
import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.NOT_BLANK;
import static com.atharva.electricityservicemanagement.platform.constants.TenantConstants.PROVIDER_NAME_INVALID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TenantOnBoardRequest {
    @NotBlank(message = NOT_BLANK)
    @NotNull(message = "NOT_NULL")
    @Pattern(regexp = "[A-Za-z][A-Za-z0-9 ]{1,49}",message = PROVIDER_NAME_INVALID)
    private String providerName;
    @Email(message = EMAIL)
    @NotBlank(message = NOT_BLANK)
    @NotNull(message = "NOT_NULL")
    private String tenantPocEmail;
}
