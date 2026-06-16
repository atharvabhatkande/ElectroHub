package com.coditas.electricityservicemanagement.tenant.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import static com.coditas.electricityservicemanagement.common.constants.ValidationConstants.NOT_BLANK;
import static com.coditas.electricityservicemanagement.common.constants.ValidationConstants.NOT_NULL;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MeterConnectionRequest {
    @NotNull(message = NOT_NULL)
    private String tenantId;
    @NotNull(message = NOT_NULL)
    @NotBlank(message = NOT_BLANK)
    private String customerEmail;
    @NotNull(message = NOT_NULL)
    private Long meterTypeId;
    @NotNull(message = NOT_NULL)
    private Long addressId;
}
