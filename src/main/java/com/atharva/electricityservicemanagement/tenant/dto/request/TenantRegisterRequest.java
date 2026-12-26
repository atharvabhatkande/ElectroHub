package com.atharva.electricityservicemanagement.tenant.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TenantRegisterRequest {
    @Email
    @NotBlank(message = NOT_BLANK)
    @NotNull(message = NOT_NULL)
    private String username;
    @NotBlank(message = NOT_BLANK)
    @NotNull(message = NOT_NULL)
    @Size(min = 6,message = PASSWORD_SIZE)
    private String password;
    @NotBlank(message = NOT_BLANK)
    @NotNull(message = NOT_NULL)
    private String code;

    @NotBlank(message = NOT_BLANK)
    @Pattern(regexp = NAME_PATTERN,message = NAME_INVALID)
    private String fullName;
}
