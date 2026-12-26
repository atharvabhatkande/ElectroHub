package com.atharva.electricityservicemanagement.platform.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.NOT_BLANK;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class RefreshTokenRequest {
    @NotBlank(message = NOT_BLANK)
    private String refreshToken;
}
