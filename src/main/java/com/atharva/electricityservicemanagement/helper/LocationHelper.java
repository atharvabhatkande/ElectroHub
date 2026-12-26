package com.atharva.electricityservicemanagement.helper;

import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.platform.entity.Area;
import com.atharva.electricityservicemanagement.platform.entity.City;
import com.atharva.electricityservicemanagement.platform.entity.District;
import com.atharva.electricityservicemanagement.tenant.entity.TenantArea;
import com.atharva.electricityservicemanagement.tenant.entity.TenantCity;
import com.atharva.electricityservicemanagement.tenant.entity.TenantDistrict;
import com.atharva.electricityservicemanagement.tenant.repository.TenantAreaRepository;
import com.atharva.electricityservicemanagement.tenant.repository.TenantCityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.*;

/**
 * The platform and every tenant have their own location tables with their own ids.
 * The same place is recognised by its names: area, city, district and state must all be equal.
 * The area name alone is not enough, because two cities can both have a "Shivaji Nagar".
 */
@Component
@RequiredArgsConstructor
public class LocationHelper {
    private final TenantAreaRepository tenantAreaRepository;
    private final TenantCityRepository tenantCityRepository;

    /**
     * Call after switching to the tenant. Returns the ids of the tenant areas that are one of the given platform areas.
     * Empty if the tenant has no area with this name, 404 if it only has one in another city.
     */
    public List<Long> findTenantAreaIds(String areaName,List<Area> areas){
        List<TenantArea> tenantAreas=tenantAreaRepository.findByName(areaName);
        List<Long> ids=tenantAreas.stream()
                .filter(tenantArea->areas.stream().anyMatch(area->isSameArea(area,tenantArea)))
                .map(TenantArea::getId)
                .toList();
        if(ids.isEmpty() && !tenantAreas.isEmpty()){
            throw new NotFoundException(AREA+" "+NOT_FOUND);
        }
        return ids;
    }

    public List<Long> findTenantCityIds(String cityName,List<City> cities){
        List<TenantCity> tenantCities=tenantCityRepository.findByName(cityName);
        List<Long> ids=tenantCities.stream()
                .filter(tenantCity->cities.stream().anyMatch(city->isSameCity(city,tenantCity)))
                .map(TenantCity::getId)
                .toList();
        if(ids.isEmpty() && !tenantCities.isEmpty()){
            throw new NotFoundException(CITY+" "+NOT_FOUND);
        }
        return ids;
    }

    public boolean isSameArea(Area area,TenantArea tenantArea){
        return area.getName().equalsIgnoreCase(tenantArea.getName())
                && tenantArea.getCity()!=null
                && isSameCity(area.getCity(),tenantArea.getCity());
    }

    private boolean isSameCity(City city,TenantCity tenantCity){
        District district=city.getDistrict();
        TenantDistrict tenantDistrict=tenantCity.getDistrict();
        return city.getName().equalsIgnoreCase(tenantCity.getName())
                && tenantDistrict!=null && tenantDistrict.getState()!=null
                && district.getName().equalsIgnoreCase(tenantDistrict.getName())
                && district.getState().getName().equalsIgnoreCase(tenantDistrict.getState().getName());
    }
}
