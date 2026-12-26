package com.atharva.electricityservicemanagement.platform.mappers;

import com.atharva.electricityservicemanagement.platform.dto.response.LocationResponse;
import com.atharva.electricityservicemanagement.platform.entity.Area;
import com.atharva.electricityservicemanagement.platform.entity.City;
import com.atharva.electricityservicemanagement.platform.entity.District;
import com.atharva.electricityservicemanagement.platform.entity.State;
import com.atharva.electricityservicemanagement.platform.enums.LocationType;
import org.springframework.stereotype.Component;

@Component
public class LocationMapper {

    public LocationResponse toDto(State state){
        return new LocationResponse(LocationType.STATE,state.getId(),state.getName());
    }

    public LocationResponse toDto(District district){
        return new LocationResponse(LocationType.DISTRICT,district.getId(),district.getName());
    }

    public LocationResponse toDto(City city){
        return new LocationResponse(LocationType.CITY,city.getId(),city.getName());
    }

    public LocationResponse toDto(Area area){
        return new LocationResponse(LocationType.AREA,area.getId(),area.getName());
    }
}
