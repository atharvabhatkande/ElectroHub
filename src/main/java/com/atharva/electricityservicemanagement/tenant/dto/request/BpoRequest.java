package com.atharva.electricityservicemanagement.tenant.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class BpoRequest {
    @NotBlank(message = NOT_BLANK)
    @Size(max = 100,message = TOO_LONG)
    private String bpoName;

    @NotNull(message = NOT_NULL)
    private Long stateId;
}
