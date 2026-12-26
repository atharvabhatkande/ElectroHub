package com.atharva.electricityservicemanagement.tenant.dto.response;

import com.atharva.electricityservicemanagement.tenant.enums.MeterConnectionStatus;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MeterInstallationResponse {

   private CustomerResponse customerResponse;
   private MeterTypeResponse meterTypeResponse;

   private MeterConnectionStatus connectionStatus;
   private CustomerAddressResponse customerAddressResponse;
}
