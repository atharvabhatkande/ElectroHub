package com.atharva.electricityservicemanagement.common.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AccountStatusRequest {
    @NotNull(message = NOT_NULL)
    private Boolean enabled;
}
