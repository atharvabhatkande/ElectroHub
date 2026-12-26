package com.atharva.electricityservicemanagement.platform.dto.request;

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
public class ServiceAreaAssignRequest {
    @NotNull(message = NOT_NULL)
    private Long serviceAreaId;
    @Email(message = EMAIL)
    @NotNull(message = NOT_NULL)
    @NotBlank(message = NOT_BLANK)
    private String employeeEmail;

}
