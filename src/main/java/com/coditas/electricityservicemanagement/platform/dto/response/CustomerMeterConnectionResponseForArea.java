package com.coditas.electricityservicemanagement.platform.dto.response;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CustomerMeterConnectionResponseForArea {
    private Long customerAddressId;
    private Long customerId;
    private String customerName;
    private String meterType;
    private String meterDescription;
}
