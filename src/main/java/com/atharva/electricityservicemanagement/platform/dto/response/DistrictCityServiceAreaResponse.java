package com.atharva.electricityservicemanagement.platform.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DistrictCityServiceAreaResponse {

    private Long districtId;
    private String districtName;
    private List<CityServiceAreaResponse>cities;
}
