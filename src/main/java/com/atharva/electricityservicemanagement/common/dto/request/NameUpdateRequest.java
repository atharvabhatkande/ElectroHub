package com.atharva.electricityservicemanagement.common.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.*;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class NameUpdateRequest {
    @NotBlank(message = NOT_BLANK)
    @Pattern(regexp = NAME_PATTERN,message = NAME_INVALID)
    private String fullName;
}
