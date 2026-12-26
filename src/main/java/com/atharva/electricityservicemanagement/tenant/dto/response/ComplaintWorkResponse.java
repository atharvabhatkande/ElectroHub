package com.atharva.electricityservicemanagement.tenant.dto.response;

import com.atharva.electricityservicemanagement.tenant.enums.ComplaintStatus;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ComplaintWorkResponse {
    private Long complaintId;
    private String description;
    private ComplaintStatus status;
    private String customerName;
    private String customerMobileNo;
    private String meterNo;
    private CustomerAddressResponse address;
}
