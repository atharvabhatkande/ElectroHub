package com.atharva.electricityservicemanagement.tenant.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ComplaintRequest {
    @NotNull(message = NOT_NULL)
    private Long customerMeterId;

    @NotBlank(message = NOT_BLANK)
    @Size(max = 1000,message = TOO_LONG)
    private String description;
}
