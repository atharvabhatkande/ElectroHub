package com.atharva.electricityservicemanagement.platform.dto.response;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AreaResponse {
    private Long areaId;
    private String areaName;
    private String pincode;

    private CityResponse city;
}
