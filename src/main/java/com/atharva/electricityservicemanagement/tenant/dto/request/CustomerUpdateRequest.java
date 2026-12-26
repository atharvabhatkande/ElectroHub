package com.atharva.electricityservicemanagement.tenant.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CustomerUpdateRequest {
    @NotBlank(message = NOT_BLANK)
    @Size(max = 100,message = TOO_LONG)
    private String customerName;

    @NotBlank(message = NOT_BLANK)
    @Pattern(regexp = MOBILE_PATTERN,message = MOBILE_INVALID)
    private String mobileNo;
}
