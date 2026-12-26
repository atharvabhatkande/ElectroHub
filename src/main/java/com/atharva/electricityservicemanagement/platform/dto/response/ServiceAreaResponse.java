package com.atharva.electricityservicemanagement.platform.dto.response;

import com.atharva.electricityservicemanagement.platform.enums.ServiceType;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ServiceAreaResponse {

    private Long serviceAreaId;
    private Long areaId;
    private String areaName;

    private Long employeeId;
    //the email of the technician or biller
    private String employeeEmail;

    private ServiceType serviceType;

}
