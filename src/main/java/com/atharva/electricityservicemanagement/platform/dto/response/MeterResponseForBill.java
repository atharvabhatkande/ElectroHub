package com.atharva.electricityservicemanagement.platform.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.atharva.electricityservicemanagement.tenant.enums.CustomerMeterStatus;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MeterResponseForBill {
    private String customerMeterNo;
    private String meterType;
    private CustomerMeterStatus meterStatus;
    private Long initialReading;
    private LocalDateTime installationDate;
    private BigDecimal ratePerUnit;
    private BigDecimal fixedCharge;
    private int photosRequired;
    private int photosInterval;
}
