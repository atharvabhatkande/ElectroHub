package com.atharva.electricityservicemanagement.platform.dto.response;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class EmployeeServiceAreaResponse {
    private Long employeeId;
    private String employeeName;
}
