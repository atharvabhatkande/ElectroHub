package com.coditas.electricityservicemanagement.platform.dto.response;

import com.coditas.electricityservicemanagement.tenant.dto.response.CustomerAddressResponse;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CustomerDetailsForInstallation {
    private Long meterConnectionRequestId;
    private Long meterConnectionId;
    private String customerName;
    private String customerEmail;
    private String meterType;
    private CustomerAddressResponse address;
}
