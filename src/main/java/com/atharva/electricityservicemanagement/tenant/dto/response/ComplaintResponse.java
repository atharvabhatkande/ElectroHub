package com.atharva.electricityservicemanagement.tenant.dto.response;

import com.atharva.electricityservicemanagement.tenant.enums.ComplaintStatus;
import com.atharva.electricityservicemanagement.tenant.enums.RoleType;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ComplaintResponse {
    private Long complaintId;
    private Long customerId;
    private String customerName;
    private String meterNo;
    private String area;
    private String description;
    private ComplaintStatus status;
    //the level that must solve the complaint
    private RoleType handlerRole;
    private Long technicianId;
    private String technicianName;
    private LocalDateTime createdAt;
    private LocalDateTime resolvedAt;
    private String resolutionNote;
}
