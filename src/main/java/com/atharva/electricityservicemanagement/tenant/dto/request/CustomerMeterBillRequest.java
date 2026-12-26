package com.atharva.electricityservicemanagement.tenant.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CustomerMeterBillRequest {
    @NotBlank(message = NOT_BLANK)
    private String meterNo;

    @NotNull(message = NOT_NULL)
    private Long meterReadingId;
}
