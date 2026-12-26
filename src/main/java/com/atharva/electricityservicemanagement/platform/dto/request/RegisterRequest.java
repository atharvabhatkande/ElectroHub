package com.atharva.electricityservicemanagement.platform.dto.request;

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
public class RegisterRequest {
    @NotNull(message = NOT_NULL)
    @NotBlank(message = NOT_BLANK)
    private String username;

    @NotNull(message = NOT_NULL)
    @NotBlank(message = NOT_BLANK)
    @Size(min = 6,message = PASSWORD_SIZE)
    private String password;
    @NotNull(message = NOT_NULL)
    @NotBlank(message = NOT_BLANK)
    private String code;

    @NotBlank(message = NOT_BLANK)
    @Pattern(regexp = NAME_PATTERN,message = NAME_INVALID)
    private String fullName;
}
