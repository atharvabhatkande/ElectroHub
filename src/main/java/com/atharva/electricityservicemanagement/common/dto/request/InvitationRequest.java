package com.atharva.electricityservicemanagement.common.dto.request;

import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.*;
import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.NOT_BLANK;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class InvitationRequest {
    @NotBlank(message = NOT_BLANK)
    @Email(message = EMAIL)
    private String email;
    private String tenantId;
    @NotNull(message = NOT_NULL)
    private RoleType role;

}
