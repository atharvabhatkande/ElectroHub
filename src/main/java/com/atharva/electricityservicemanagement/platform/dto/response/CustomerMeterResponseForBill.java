package com.atharva.electricityservicemanagement.platform.dto.response;

import com.atharva.electricityservicemanagement.tenant.dto.response.CustomerAddressResponse;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CustomerMeterResponseForBill {
    private String customerName;
    private String customerEmail;
    private MeterResponseForBill meter;
    private CustomerAddressResponse address;
}
