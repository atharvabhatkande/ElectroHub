package com.coditas.electricityservicemanagement.platform.dto.response;


import lombok.*;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AllCustomerMeterConnectionResponse {
    private Long customerId;
    private String customerName;
    private String customerEmail;

    private List<CustomerMeterResponse>meters;
}
