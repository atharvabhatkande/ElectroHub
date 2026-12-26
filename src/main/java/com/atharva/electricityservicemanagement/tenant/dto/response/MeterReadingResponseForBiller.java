package com.atharva.electricityservicemanagement.tenant.dto.response;

import lombok.*;

import java.time.LocalDateTime;
import java.time.YearMonth;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MeterReadingResponseForBiller {
    private Long meterReadingId;
    private String meterNo;
    private String customerName;
    private String customerEmail;
    private Long previousReading;
    private Long currentReading;
    private YearMonth billingMonth;
    private LocalDateTime readingDate;
    //id of the platform user who entered the reading
    private Long capturedBy;
    //empty if the location is unknown
    private Double latitude;
    private Double longitude;
    private boolean billed;
}
