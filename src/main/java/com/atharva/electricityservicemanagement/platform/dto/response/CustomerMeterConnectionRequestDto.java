package com.atharva.electricityservicemanagement.platform.dto.response;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CustomerMeterConnectionRequestDto {
    @NotBlank(message = NOT_BLANK)
    @NotNull(message = NOT_NULL)
    @Email(message = EMAIL)
    private String customerEmail;
    @NotNull(message = NOT_NULL)
    private Long customerMeterConnectionId;
    @NotNull(message = NOT_NULL)
    private Long technicianId;
    @NotBlank(message = NOT_BLANK)
    @NotNull(message = NOT_NULL)
    private String tenantId;
}
