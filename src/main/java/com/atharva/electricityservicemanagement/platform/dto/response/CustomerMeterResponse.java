package com.atharva.electricityservicemanagement.platform.dto.response;

import lombok.*;

import java.time.LocalDateTime;

import com.atharva.electricityservicemanagement.tenant.enums.CustomerMeterStatus;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CustomerMeterResponse {
    private Long customerMeterConnectionId;
    //empty until the meter is installed
    private Long customerMeterId;
    private String meterNo;
    private CustomerMeterStatus meterStatus;
    private Long initialReading;
    private LocalDateTime installationDate;
    private Long meterTypeId;
    private String meterType;
    private String meterDescription;
    private String customerArea;
}
