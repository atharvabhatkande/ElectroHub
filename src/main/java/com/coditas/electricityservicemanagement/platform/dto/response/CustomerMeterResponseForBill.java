package com.coditas.electricityservicemanagement.platform.dto.response;

import com.coditas.electricityservicemanagement.tenant.dto.response.CustomerAddressResponse;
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
