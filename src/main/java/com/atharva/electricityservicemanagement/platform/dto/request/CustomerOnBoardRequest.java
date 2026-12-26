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
public class CustomerOnBoardRequest {
    @NotNull(message = NOT_NULL)
    @Email(message = EMAIL)
    private String username;
    @NotNull(message = NOT_NULL)
    @NotBlank(message = NOT_BLANK)
    private String tenantId;
    @NotNull(message = NOT_NULL)
    @NotBlank(message = NOT_BLANK)
    private String customerName;
    @NotNull(message = NOT_NULL)
    @NotBlank(message = NOT_BLANK)
    private String mobileNo;
    @NotNull(message = NOT_NULL)
    private Long stateId;
    @NotNull(message = NOT_NULL)
    private Long districtId;
    @NotNull(message = NOT_NULL)
    private Long cityId;
    @NotNull(message = NOT_NULL)
    private Long areaId;
    @NotNull(message = NOT_NULL)
    @NotBlank(message = NOT_BLANK)
    private String addressLine;
    private String landMark;

}
