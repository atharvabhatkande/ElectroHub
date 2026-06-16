package com.coditas.electricityservicemanagement.platform.dto.response;

import com.coditas.electricityservicemanagement.platform.enums.ServiceType;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ServiceAreaResponse {

    private String areaName;

    private String technicianEmail;

    private ServiceType serviceType;

}
