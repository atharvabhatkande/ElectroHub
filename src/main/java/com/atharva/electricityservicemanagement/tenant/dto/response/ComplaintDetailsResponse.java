package com.atharva.electricityservicemanagement.tenant.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ComplaintDetailsResponse {
    private ComplaintResponse complaint;
    private String customerMobileNo;
    private CustomerAddressResponse address;
    //oldest first
    private List<ComplaintAssignmentResponse> assignments;
}
