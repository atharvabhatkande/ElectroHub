package com.coditas.electricityservicemanagement.tenant.dto.request;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CustomerMeterBillRequest {

    private String meterNo;
    private Long meterReadingId;
}
