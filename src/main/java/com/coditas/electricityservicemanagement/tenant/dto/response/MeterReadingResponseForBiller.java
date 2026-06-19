package com.coditas.electricityservicemanagement.tenant.dto.response;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MeterReadingResponseForBiller {
    private Long meterReadingId;
    private String customerName;
    private String customerEmail;
    private Long previousReading;
    private Long currentReading;
}
