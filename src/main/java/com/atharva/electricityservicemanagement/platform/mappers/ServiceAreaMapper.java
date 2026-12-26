package com.atharva.electricityservicemanagement.platform.mappers;

import com.atharva.electricityservicemanagement.platform.dto.response.*;
import com.atharva.electricityservicemanagement.platform.entity.City;
import com.atharva.electricityservicemanagement.platform.entity.District;
import com.atharva.electricityservicemanagement.platform.entity.ServiceArea;
import com.atharva.electricityservicemanagement.platform.entity.State;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class ServiceAreaMapper {

    public ServiceAreaResponse serviceAreaResponse(ServiceArea serviceArea){
        return ServiceAreaResponse.builder()
                .serviceAreaId(serviceArea.getId())
                .areaId(serviceArea.getArea().getId())
                .areaName(serviceArea.getArea().getName())
                .employeeId(serviceArea.getEmployee().getId())
                .employeeEmail(serviceArea.getEmployee().getUsername())
                .serviceType(serviceArea.getServiceType())
                .build();
    }

    //the parent is a parameter, because an empty list cannot tell which city, district or state it belongs to
    public CityServiceAreaResponse cityServiceAreaResponse(City city,List<ServiceArea> serviceAreaList){
        return CityServiceAreaResponse.builder()
                .cityId(city.getId())
                .cityName(city.getName())
                .serviceAreas(serviceAreaList.stream().map(this::serviceAreaResponse).toList())
                .build();
    }

    public DistrictCityServiceAreaResponse districtCityServiceAreaResponse(District district,List<ServiceArea>serviceAreaList){
        Map<Long,List<ServiceArea>>cityServiceAreas=serviceAreaList.stream()
                .collect(Collectors.groupingBy(serviceArea -> serviceArea.getArea().getCity().getId(),LinkedHashMap::new,Collectors.toList()));
        List<CityServiceAreaResponse>cities=cityServiceAreas.values().stream()
                .map(serviceAreas -> cityServiceAreaResponse(serviceAreas.getFirst().getArea().getCity(),serviceAreas))
                .toList();
        return DistrictCityServiceAreaResponse.builder()
                .districtId(district.getId())
                .districtName(district.getName())
                .cities(cities)
                .build();
    }

    public StateDistrictCityServiceAreaResponse stateDistrictCityServiceAreaResponse(State state,List<ServiceArea>serviceAreaList){
        Map<Long,List<ServiceArea>>districtServiceAreas=serviceAreaList.stream()
                .collect(Collectors.groupingBy(serviceArea -> serviceArea.getArea().getCity().getDistrict().getId(),LinkedHashMap::new,Collectors.toList()));
        List<DistrictCityServiceAreaResponse>districts=districtServiceAreas.values().stream()
                .map(serviceAreas -> districtCityServiceAreaResponse(serviceAreas.getFirst().getArea().getCity().getDistrict(),serviceAreas))
                .toList();
        return StateDistrictCityServiceAreaResponse.builder()
                .stateId(state.getId())
                .stateName(state.getName())
                .districts(districts)
                .build();
    }

    public List<StateDistrictCityServiceAreaResponse>stateDistrictCityServiceAreaResponseList(List<ServiceArea>serviceAreaList){
        Map<Long,List<ServiceArea>>stateServiceAreas=serviceAreaList.stream()
                .collect(Collectors.groupingBy(serviceArea -> serviceArea.getArea().getCity().getDistrict().getState().getId(),LinkedHashMap::new,Collectors.toList()));
        return stateServiceAreas.values().stream()
                .map(serviceAreas -> stateDistrictCityServiceAreaResponse(serviceAreas.getFirst().getArea().getCity().getDistrict().getState(),serviceAreas))
                .toList();
    }

    public EmployeeServiceAreaResponse employeeServiceAreaResponse(ServiceArea serviceArea){

        return EmployeeServiceAreaResponse.builder()
                .employeeId(serviceArea.getEmployee().getId())
                .employeeName(serviceArea.getEmployee().getUsername())
                .build();
    }
}
