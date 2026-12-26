package com.atharva.electricityservicemanagement.platform.dto.request;

import com.atharva.electricityservicemanagement.platform.enums.BillingStatus;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.NOT_NULL;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TenantBillingStatusUpdateRequest {
    @NotNull(message = NOT_NULL)
    private BillingStatus billingStatus;
}
