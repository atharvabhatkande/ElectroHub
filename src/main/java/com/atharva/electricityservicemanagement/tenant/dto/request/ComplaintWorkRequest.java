package com.atharva.electricityservicemanagement.tenant.dto.request;

import com.atharva.electricityservicemanagement.tenant.enums.ComplaintStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ComplaintWorkRequest {
    //IN_PROGRESS or FIXED
    @NotNull(message = NOT_NULL)
    private ComplaintStatus status;

    @Size(max = 500,message = TOO_LONG)
    private String note;
}
