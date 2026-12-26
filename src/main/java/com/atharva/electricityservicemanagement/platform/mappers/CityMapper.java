package com.atharva.electricityservicemanagement.platform.mappers;

import com.atharva.electricityservicemanagement.platform.dto.response.*;
import com.atharva.electricityservicemanagement.platform.entity.City;
import com.atharva.electricityservicemanagement.platform.entity.District;
import com.atharva.electricityservicemanagement.platform.entity.State;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


@Component
public class CityMapper {

  public DistrictCityResponse districtCityResponse(District district, Page<City> cityList){
      List<CityResponseItem>cityResponseItems=cityList.stream().map(this::cityResponseItem).toList();
      return DistrictCityResponse.builder()
              .districtId(district.getId())
              .districtName(district.getName())
              .cityResponse(cityResponseItems)
              .build();

  }

  public CityResponseItem cityResponseItem(City city){
      return CityResponseItem.builder()
              .cityName(city.getName())
              .cityHeadEmail(city.getCityHead().getUsername())
              .cityId(city.getId())
              .build();
  }


  public CityResponse cityResponse(City city){
      return CityResponse.builder()
              .cityName(city.getName())
              .cityHeadEmail(city.getCityHead().getUsername())
              .cityId(city.getId())
              .build();
  }


  //the state is a parameter, because an empty list cannot tell which state it belongs to
  public StateDistrictCityResponse stateDistrictCityResponse(State state,List<City>cities){
      Map<Long,List<City>>districtCities=cities.stream()
              .collect(Collectors.groupingBy(city -> city.getDistrict().getId(),LinkedHashMap::new,Collectors.toList()));
      List<DistrictCityResponseItem>districts=districtCities.values().stream()
              .map(citiesOfDistrict -> districtCityResponseItem(citiesOfDistrict.getFirst().getDistrict(),citiesOfDistrict))
              .toList();
      return StateDistrictCityResponse.builder()
              .stateId(state.getId())
              .stateName(state.getName())
              .districtCityResponse(districts)
              .build();
  }

  public DistrictCityResponseItem districtCityResponseItem(District district,List<City>cities){
      return DistrictCityResponseItem.builder()
              .districtId(district.getId())
              .districtName(district.getName())
              .districtHeadEmail(district.getDistrictHead().getUsername())
              .cityResponse(cities.stream().map(this::cityResponseItem).toList())
              .build();
  }

  public List<StateDistrictCityResponse>stateDistrictCityResponseList(List<City>cities){
      Map<Long,List<City>>stateCities=cities.stream()
              .collect(Collectors.groupingBy(city -> city.getDistrict().getState().getId(),LinkedHashMap::new,Collectors.toList()));
      return stateCities.values().stream()
              .map(citiesOfState -> stateDistrictCityResponse(citiesOfState.getFirst().getDistrict().getState(),citiesOfState))
              .toList();
  }
}
