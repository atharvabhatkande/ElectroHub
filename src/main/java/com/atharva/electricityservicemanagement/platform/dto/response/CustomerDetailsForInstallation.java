package com.atharva.electricityservicemanagement.platform.dto.response;

import com.atharva.electricityservicemanagement.platform.enums.ConnectionRequestStatus;
import com.atharva.electricityservicemanagement.tenant.dto.response.CustomerAddressResponse;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CustomerDetailsForInstallation {
    private Long meterConnectionRequestId;
    private Long meterConnectionId;
    private ConnectionRequestStatus requestStatus;
    private String customerName;
    private String customerEmail;
    private String meterType;
    private CustomerAddressResponse address;
}
