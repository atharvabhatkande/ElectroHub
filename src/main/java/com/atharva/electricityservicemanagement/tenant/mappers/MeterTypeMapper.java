package com.atharva.electricityservicemanagement.tenant.mappers;

import com.atharva.electricityservicemanagement.platform.dto.response.CrmMeterDetailsResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.MeterTypeResponse;
import com.atharva.electricityservicemanagement.tenant.entity.MeterType;
import org.springframework.stereotype.Component;

@Component
public class MeterTypeMapper {

    public MeterTypeResponse meterTypeResponse(MeterType meterType){

        return MeterTypeResponse.builder()
                .meterTypeId(meterType.getId())
                .meterTypeName(meterType.getName())
                .description(meterType.getDescription())
                .ratePerUnit(meterType.getRatePerUnit())
                .fixedCharge(meterType.getFixedCharge())
                .photosRequired(meterType.getPhotosRequired())
                .photosInterval(meterType.getPhotosInterval())
                .build();
    }

    public CrmMeterDetailsResponse crmMeterDetailsResponse(MeterType meterType){

        return CrmMeterDetailsResponse.builder()
                .meterTypeId(meterType.getId())
                .meterName(meterType.getName())
                .description(meterType.getDescription())
                .ratePerUnit(meterType.getRatePerUnit())
                .fixedCharge(meterType.getFixedCharge())
                .build();
    }
}
