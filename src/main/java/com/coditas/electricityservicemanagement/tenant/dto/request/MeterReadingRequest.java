package com.coditas.electricityservicemanagement.tenant.dto.request;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MeterReadingRequest {

    private String meterNo;
    private Long currentReading;
}
