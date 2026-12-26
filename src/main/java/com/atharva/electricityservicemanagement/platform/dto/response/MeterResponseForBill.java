package com.atharva.electricityservicemanagement.platform.dto.response;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MeterResponseForBill {
    private String customerMeterNo;
    private String meterType;
    private double ratePerUnit;
    private double fixedCharge;
    private int photosRequired;
    private int photosInterval;
}
