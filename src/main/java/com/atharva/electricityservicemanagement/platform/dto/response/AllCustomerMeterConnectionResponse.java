package com.atharva.electricityservicemanagement.platform.dto.response;


import lombok.*;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AllCustomerMeterConnectionResponse {
    private String customerName;
    private String customerEmail;

    private List<CustomerMeterResponse>meters;
}
