package com.atharva.electricityservicemanagement.tenant.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ComplaintAssignRequest {
    @NotNull(message = NOT_NULL)
    private Long technicianId;
}
