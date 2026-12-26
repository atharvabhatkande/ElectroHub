package com.atharva.electricityservicemanagement.platform.dto.response;

import com.atharva.electricityservicemanagement.platform.enums.ConnectionRequestStatus;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ConnectionRequestResponse {
    private Long requestId;
    private Long customerMeterConnectionId;
    private String customerEmail;
    private Long technicianId;
    private String technicianName;
    private ConnectionRequestStatus requestStatus;
    private LocalDateTime assignedAt;
    private LocalDateTime completedAt;
}
