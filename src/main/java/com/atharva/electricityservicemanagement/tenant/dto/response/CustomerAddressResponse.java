package com.atharva.electricityservicemanagement.tenant.dto.response;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CustomerAddressResponse {
    private Long addressId;
    private String state;
    private String district;
    private String city;
    private String area;
    private String pincode;
    private String addressLine;
    private String landMark;
}
