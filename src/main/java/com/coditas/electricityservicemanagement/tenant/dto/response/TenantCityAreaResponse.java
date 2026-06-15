package com.coditas.electricityservicemanagement.tenant.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TenantCityAreaResponse {

    private Long cityId;
    private String cityName;

    private List<TenantAreaResponse> areas;
}
