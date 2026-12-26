package com.atharva.electricityservicemanagement.platform.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DistrictCityAreaResponse {
    private Long districtId;
    private String districtName;
    private List<CityAreaResponse>cities;
}
