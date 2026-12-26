package com.atharva.electricityservicemanagement.tenant.dto.request;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.*;

//fields that are left out stay unchanged
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class BpoUpdateRequest {
    @Pattern(regexp = NOT_BLANK_PATTERN,message = NOT_BLANK)
    @Size(max = 100,message = TOO_LONG)
    private String bpoName;

    private Boolean active;
}
