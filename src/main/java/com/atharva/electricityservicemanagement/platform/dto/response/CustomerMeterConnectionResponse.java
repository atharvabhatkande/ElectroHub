package com.atharva.electricityservicemanagement.platform.dto.response;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CustomerMeterConnectionResponse {
    private Long customerMeterConnectionId;
    private String customerEmail;
    private Long meterTypeId;
    private String meterType;
    private String meterDescription;
    private String customerArea;
}
