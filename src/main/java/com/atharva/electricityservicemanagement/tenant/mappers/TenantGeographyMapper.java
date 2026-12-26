package com.atharva.electricityservicemanagement.tenant.mappers;

import com.atharva.electricityservicemanagement.tenant.dto.response.*;
import com.atharva.electricityservicemanagement.tenant.entity.TenantArea;
import com.atharva.electricityservicemanagement.tenant.entity.TenantCity;
import com.atharva.electricityservicemanagement.tenant.entity.TenantDistrict;
import com.atharva.electricityservicemanagement.tenant.entity.TenantState;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class TenantGeographyMapper {

    public TenantStateResponse tenantStateResponse(TenantState tenantState){
        return TenantStateResponse.builder().stateId(tenantState.getId()).stateName(tenantState.getName()).build();
    }

    public TenantDistrictResponse tenantDistrictResponse(TenantDistrict tenantDistrict){
        return TenantDistrictResponse.builder()
                .districtId(tenantDistrict.getId())
                .districtName(tenantDistrict.getName())
                .build();
    }

    public TenantStateDistrictResponse tenantStateDistrictResponse(TenantState tenantState,List<TenantDistrict>districts){
        List<TenantDistrictResponse>tenantDistrictResponses=districts.stream().map(this::tenantDistrictResponse).toList();
        return TenantStateDistrictResponse.builder()
                .stateId(tenantState.getId())
                .stateName(tenantState.getName())
                .districts(tenantDistrictResponses)
                .build();
    }

    public List<TenantStateDistrictResponse>tenantStateDistrictResponseList(List<TenantDistrict>tenantDistrictList){

        Map<Long,List<TenantDistrict>>stateDistricts=tenantDistrictList.stream().collect(Collectors.groupingBy(tenantDistrict -> tenantDistrict.getState().getId()));

        return stateDistricts.values().stream().map(districts->tenantStateDistrictResponse(districts.getFirst().getState(),districts)).toList();

    }

    public TenantCityResponse tenantCityResponse(TenantCity tenantCity){
        return TenantCityResponse.builder()
                .cityId(tenantCity.getId())
                .cityName(tenantCity.getName())
                .build();
    }

    public TenantDistrictCityResponse tenantDistrictCityResponse(TenantDistrict tenantDistrict,List<TenantCity>tenantCityList){
        List<TenantCityResponse>tenantCityResponses=tenantCityList.stream().map(this::tenantCityResponse).toList();
        return TenantDistrictCityResponse.builder()
                .districtId(tenantDistrict.getId())
                .districtName(tenantDistrict.getName())
                .cities(tenantCityResponses)
                .build();
    }

    public TenantStateDistrictCityResponse tenantStateDistrictCityResponse(TenantState tenantState,List<TenantCity>tenantCityList){

        Map<Long,List<TenantCity>>districtCities=tenantCityList.stream().collect(Collectors.groupingBy(tenantCity -> tenantCity.getDistrict().getId()));
        List<TenantDistrictCityResponse>tenantDistrictCityResponses=districtCities.values().stream().map(cities->tenantDistrictCityResponse(cities.getFirst().getDistrict(),cities)).toList();
        return TenantStateDistrictCityResponse.builder()
                .stateId(tenantState.getId())
                .stateName(tenantState.getName())
                .districts(tenantDistrictCityResponses)
                .build();
    }

    public List<TenantStateDistrictCityResponse> tenantStateDistrictCityResponseList(List<TenantCity>tenantCities){

        Map<Long,List<TenantCity>>statesCities=tenantCities.stream().collect(Collectors.groupingBy(tenantCity -> tenantCity.getDistrict().getState().getId()));

        return statesCities.values().stream().map(cities->tenantStateDistrictCityResponse(cities.getFirst().getDistrict().getState(),cities)).toList();
    }



    public TenantAreaResponse tenantAreaResponse(TenantArea tenantArea){
        return TenantAreaResponse.builder()
                .areaId(tenantArea.getId())
                .areaName(tenantArea.getName())
                .pincode(tenantArea.getPincode())
                .build();
    }

    public TenantCityAreaResponse tenantCityAreaResponse(TenantCity tenantCity,List<TenantArea>tenantAreas){
        List<TenantAreaResponse>tenantAreaResponses=tenantAreas.stream().map(this::tenantAreaResponse).toList();
        return TenantCityAreaResponse.builder()
                .cityId(tenantCity.getId())
                .cityName(tenantCity.getName())
                .areas(tenantAreaResponses)
                .build();
    }
    
    public TenantDistrictCityAreaResponse tenantDistrictCityAreaResponse(TenantDistrict tenantDistrict,List<TenantArea>tenantAreas){
        Map<Long,List<TenantArea>>districtAreas=tenantAreas.stream().collect(Collectors.groupingBy(tenantArea -> tenantArea.getCity().getId()));
        List<TenantCityAreaResponse>tenantCityAreaResponseList=districtAreas.values().stream().map(areas->tenantCityAreaResponse(areas.getFirst().getCity(),areas)).toList();
        return TenantDistrictCityAreaResponse.builder()
                .districtId(tenantDistrict.getId())
                .districtName(tenantDistrict.getName())
                .cities(tenantCityAreaResponseList)
                .build();
    }

    public TenantStateDistrictCityAreaResponse tenantStateDistrictCityAreaResponse(TenantState tenantState,List<TenantArea>tenantAreas){
        Map<Long,List<TenantArea>>stateTenantAreas=tenantAreas.stream().collect(Collectors.groupingBy(tenantArea ->tenantArea.getCity().getDistrict().getId()));
        List<TenantDistrictCityAreaResponse>tenantDistrictCityAreaResponseList=stateTenantAreas.values().stream().map(areas->tenantDistrictCityAreaResponse(areas.getFirst().getCity().getDistrict(),areas)).toList();
        return TenantStateDistrictCityAreaResponse.builder()
                .stateId(tenantState.getId())
                .stateName(tenantState.getName())
                .districts(tenantDistrictCityAreaResponseList)
                .build();
    }

    public List<TenantStateDistrictCityAreaResponse>tenantStateDistrictCityAreaResponseList(List<TenantArea>tenantAreas){
        Map<Long,List<TenantArea>>stateAreas=tenantAreas.stream().collect(Collectors.groupingBy(tenantArea -> tenantArea.getCity().getDistrict().getState().getId()));

        return stateAreas.values().stream().map(areas->tenantStateDistrictCityAreaResponse(areas.getFirst().getCity().getDistrict().getState(),areas)).toList();
    }

    //one flat row with all ids, so a CRM agent can pick a location for a customer
    public TenantLocationResponse tenantLocationResponse(TenantArea tenantArea){
        TenantCity city=tenantArea.getCity();
        TenantDistrict district=city.getDistrict();
        TenantState state=district.getState();
        return TenantLocationResponse.builder()
                .stateId(state.getId())
                .stateName(state.getName())
                .districtId(district.getId())
                .districtName(district.getName())
                .cityId(city.getId())
                .cityName(city.getName())
                .areaId(tenantArea.getId())
                .areaName(tenantArea.getName())
                .pincode(tenantArea.getPincode())
                .build();
    }
}
