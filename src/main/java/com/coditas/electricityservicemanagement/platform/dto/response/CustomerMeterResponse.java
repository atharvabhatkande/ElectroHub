package com.coditas.electricityservicemanagement.platform.dto.response;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CustomerMeterResponse {

    private String meterType;
    private String meterDescription;
    private String customerArea;
}
