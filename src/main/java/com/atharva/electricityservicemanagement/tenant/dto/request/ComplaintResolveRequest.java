package com.atharva.electricityservicemanagement.tenant.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ComplaintResolveRequest {
    @NotBlank(message = NOT_BLANK)
    @Size(max = 500,message = TOO_LONG)
    private String resolutionNote;
}
