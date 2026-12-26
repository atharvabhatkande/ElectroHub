package com.atharva.electricityservicemanagement.tenant.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CustomerDetailsResponse {
    private Long customerId;
    private String customerName;
    private String customerEmail;
    private String mobileNo;
    private boolean active;
    private List<CustomerAddressResponse> addresses;
    private List<CustomerConnectionResponse> connections;
}
