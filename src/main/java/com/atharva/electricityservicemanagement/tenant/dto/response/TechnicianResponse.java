package com.atharva.electricityservicemanagement.tenant.dto.response;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TechnicianResponse {
    private Long technicianId;
    private String fullName;
    private String email;
}
