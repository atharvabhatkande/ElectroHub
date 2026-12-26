package com.atharva.electricityservicemanagement.tenant.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Set;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.NOT_NULL;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class BpoStaffRequest {
    //the complete new list. An empty list removes the person from the call centre
    @NotNull(message = NOT_NULL)
    private Set<@NotNull(message = NOT_NULL) Long> areaIds;
}
