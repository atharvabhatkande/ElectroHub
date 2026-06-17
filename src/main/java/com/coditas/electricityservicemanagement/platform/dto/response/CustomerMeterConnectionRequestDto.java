package com.coditas.electricityservicemanagement.platform.dto.response;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CustomerMeterConnectionRequestDto {
    private String customerEmail;

    private Long technicianId;

    private Long areaId;



}
