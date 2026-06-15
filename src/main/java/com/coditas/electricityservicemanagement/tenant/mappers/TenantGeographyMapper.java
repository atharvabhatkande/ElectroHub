package com.coditas.electricityservicemanagement.tenant.mappers;

import com.coditas.electricityservicemanagement.tenant.dto.response.*;
import com.coditas.electricityservicemanagement.tenant.entity.TenantArea;
import com.coditas.electricityservicemanagement.tenant.entity.TenantCity;
import com.coditas.electricityservicemanagement.tenant.entity.TenantDistrict;
import com.coditas.electricityservicemanagement.tenant.entity.TenantState;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class TenantGeographyMapper {

    public TenantStateResponse tenantStateResponse(TenantState tenantState){
        return TenantStateResponse.builder().stateName(tenantState.getName()).build();
    }

    public TenantDistrictResponse tenantDistrictResponse(TenantDistrict tenantDistrict){
        return TenantDistrictResponse.builder()
                .districtId(tenantDistrict.getId())
                .districtName(tenantDistrict.getName())
                .build();
    }

    public TenantStateDistrictResponse tenantStateDistrictResponse(List<TenantDistrict>districts){
        TenantState tenantState=districts.getFirst().getState();
        List<TenantDistrictResponse>tenantDistrictResponses=districts.stream().map(this::tenantDistrictResponse).toList();
        return TenantStateDistrictResponse.builder()
                .stateId(tenantState.getId())
                .stateName(tenantState.getName())
                .districts(tenantDistrictResponses)
                .build();
    }

    public List<TenantStateDistrictResponse>tenantStateDistrictResponseList(List<TenantDistrict>tenantDistrictList){

        Map<Long,List<TenantDistrict>>stateDistricts=tenantDistrictList.stream().collect(Collectors.groupingBy(tenantDistrict -> tenantDistrict.getState().getId()));

        return stateDistricts.values().stream().map(this::tenantStateDistrictResponse).toList();

    }

    public TenantCityResponse tenantCityResponse(TenantCity tenantCity){
        return TenantCityResponse.builder()
                .cityId(tenantCity.getId())
                .cityName(tenantCity.getName())
                .build();
    }

    public TenantDistrictCityResponse tenantDistrictCityResponse(List<TenantCity>tenantCityList){
        TenantDistrict tenantDistrict=tenantCityList.getFirst().getDistrict();
        List<TenantCityResponse>tenantCityResponses=tenantCityList.stream().map(this::tenantCityResponse).toList();
        return TenantDistrictCityResponse.builder()
                .districtId(tenantDistrict.getId())
                .districtName(tenantDistrict.getName())
                .cities(tenantCityResponses)
                .build();
    }

    public TenantStateDistrictCityResponse tenantStateDistrictCityResponse(List<TenantCity>tenantCityList){

        TenantState tenantState=tenantCityList.getFirst().getDistrict().getState();
        Map<Long,List<TenantCity>>districtCities=tenantCityList.stream().collect(Collectors.groupingBy(tenantCity -> tenantCity.getDistrict().getId()));
        List<TenantDistrictCityResponse>tenantDistrictCityResponses=districtCities.values().stream().map(this::tenantDistrictCityResponse).toList();
        return TenantStateDistrictCityResponse.builder()
                .stateId(tenantState.getId())
                .stateName(tenantState.getName())
                .districts(tenantDistrictCityResponses)
                .build();
    }

    public List<TenantStateDistrictCityResponse> tenantStateDistrictCityResponseList(List<TenantCity>tenantCities){

        Map<Long,List<TenantCity>>statesCities=tenantCities.stream().collect(Collectors.groupingBy(tenantCity -> tenantCity.getDistrict().getState().getId()));

        return statesCities.values().stream().map(this::tenantStateDistrictCityResponse).toList();
    }



    public TenantAreaResponse tenantAreaResponse(TenantArea tenantArea){
        return TenantAreaResponse.builder()
                .areaId(tenantArea.getId())
                .areaName(tenantArea.getName())
                .build();
    }

    public TenantCityAreaResponse tenantCityAreaResponse(List<TenantArea>tenantAreas){
        TenantCity tenantCity=tenantAreas.getFirst().getCity();
        List<TenantAreaResponse>tenantAreaResponses=tenantAreas.stream().map(this::tenantAreaResponse).toList();
        return TenantCityAreaResponse.builder()
                .cityId(tenantCity.getId())
                .cityName(tenantCity.getName())
                .areas(tenantAreaResponses)
                .build();
    }
    
    public TenantDistrictCityAreaResponse tenantDistrictCityAreaResponse(List<TenantArea>tenantAreas){
        TenantDistrict tenantDistrict=tenantAreas.getFirst().getCity().getDistrict();
        Map<Long,List<TenantArea>>districtAreas=tenantAreas.stream().collect(Collectors.groupingBy(tenantArea -> tenantArea.getCity().getId()));
        List<TenantCityAreaResponse>tenantCityAreaResponseList=districtAreas.values().stream().map(this::tenantCityAreaResponse).toList();
        return TenantDistrictCityAreaResponse.builder()
                .districtId(tenantDistrict.getId())
                .districtName(tenantDistrict.getName())
                .cities(tenantCityAreaResponseList)
                .build();
    }

    public TenantStateDistrictCityAreaResponse tenantStateDistrictCityAreaResponse(List<TenantArea>tenantAreas){
        TenantState tenantState=tenantAreas.getFirst().getCity().getDistrict().getState();
        Map<Long,List<TenantArea>>stateTenantAreas=tenantAreas.stream().collect(Collectors.groupingBy(tenantArea ->tenantArea.getCity().getDistrict().getId()));
        List<TenantDistrictCityAreaResponse>tenantDistrictCityAreaResponseList=stateTenantAreas.values().stream().map(this::tenantDistrictCityAreaResponse).toList();
        return TenantStateDistrictCityAreaResponse.builder()
                .stateId(tenantState.getId())
                .stateName(tenantState.getName())
                .districts(tenantDistrictCityAreaResponseList)
                .build();
    }

    public List<TenantStateDistrictCityAreaResponse>tenantStateDistrictCityAreaResponseList(List<TenantArea>tenantAreas){
        Map<Long,List<TenantArea>>stateAreas=tenantAreas.stream().collect(Collectors.groupingBy(tenantArea -> tenantArea.getCity().getDistrict().getState().getId()));

        return stateAreas.values().stream().map(this::tenantStateDistrictCityAreaResponse).toList();
    }


}
