package com.atharva.electricityservicemanagement.platform.mappers;

import com.atharva.electricityservicemanagement.platform.dto.response.*;
import com.atharva.electricityservicemanagement.platform.entity.Area;
import com.atharva.electricityservicemanagement.platform.entity.City;
import com.atharva.electricityservicemanagement.platform.entity.District;
import com.atharva.electricityservicemanagement.platform.entity.State;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class AreaMapper {

    public AreaResponse areaResponse(Area area){
        return AreaResponse.builder()
                .areaId(area.getId())
                .areaName(area.getName())
                .pincode(area.getPincode())
                .city(CityResponse.builder()
                        .cityName(area.getCity().getName())
                        .cityHeadEmail(area.getCity().getCityHead().getUsername())
                        .cityId(area.getCity().getId())
                        .build())
                .build();
    }

    //the parent is a parameter, because an empty list cannot tell which city, district or state it belongs to
    public CityAreaResponse cityAreaResponse(City city,List<Area>areaList){
        return CityAreaResponse.builder()
                .cityId(city.getId())
                .cityName(city.getName())
                .areas(areaList.stream().map(this::areaResponse).toList())
                .build();
    }

    public DistrictCityAreaResponse districtCityAreaResponse(District district,List<Area>areaList){
        Map<Long,List<Area>>cityAreas=areaList.stream()
                .collect(Collectors.groupingBy(area -> area.getCity().getId(),LinkedHashMap::new,Collectors.toList()));
        List<CityAreaResponse>cities=cityAreas.values().stream()
                .map(areas -> cityAreaResponse(areas.getFirst().getCity(),areas))
                .toList();
        return DistrictCityAreaResponse.builder()
                .districtId(district.getId())
                .districtName(district.getName())
                .cities(cities)
                .build();
    }

    public StateDistrictCityAreaResponse stateDistrictCityAreaResponse(State state,List<Area>areaList){
        Map<Long,List<Area>>districtAreas=areaList.stream()
                .collect(Collectors.groupingBy(area -> area.getCity().getDistrict().getId(),LinkedHashMap::new,Collectors.toList()));
        List<DistrictCityAreaResponse>districts=districtAreas.values().stream()
                .map(areas -> districtCityAreaResponse(areas.getFirst().getCity().getDistrict(),areas))
                .toList();
        return StateDistrictCityAreaResponse.builder()
                .stateId(state.getId())
                .stateName(state.getName())
                .districts(districts)
                .build();
    }

    public List<StateDistrictCityAreaResponse> stateDistrictCityAreaResponseList(List<Area>areaList){
        Map<Long,List<Area>>stateAreas=areaList.stream()
                .collect(Collectors.groupingBy(area -> area.getCity().getDistrict().getState().getId(),LinkedHashMap::new,Collectors.toList()));
        return stateAreas.values().stream()
                .map(areas -> stateDistrictCityAreaResponse(areas.getFirst().getCity().getDistrict().getState(),areas))
                .toList();
    }
}
