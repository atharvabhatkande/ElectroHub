package com.atharva.electricityservicemanagement.platform.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class StateDistrictCityAreaResponse {
    private Long stateId;
    private String stateName;
    private List<DistrictCityAreaResponse>districts;
}
