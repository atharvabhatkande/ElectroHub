package com.atharva.electricityservicemanagement.tenant.dto.response;

import com.atharva.electricityservicemanagement.tenant.enums.MeterConnectionStatus;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CustomerConnectionResponse {
    private Long connectionId;
    private Long addressId;
    private Long meterTypeId;
    private String meterType;
    private MeterConnectionStatus connectionStatus;
    //empty until the meter is installed
    private Long customerMeterId;
    private String meterNo;
}
