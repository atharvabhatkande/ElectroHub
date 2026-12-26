package com.atharva.electricityservicemanagement.tenant.dto.response;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ComplaintAssignmentResponse {
    private Long technicianId;
    private String technicianName;
    private String technicianEmail;
    private String assignedBy;
    private LocalDateTime assignedAt;
    private LocalDateTime completedAt;
    private String note;
}
