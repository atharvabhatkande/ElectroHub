package com.atharva.electricityservicemanagement.platform.service;

import com.atharva.electricityservicemanagement.common.config.TenantContext;
import com.atharva.electricityservicemanagement.common.config.TenantSchemaResolver;
import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.exception.AuthorizationException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.helper.CityHeadHelper;
import com.atharva.electricityservicemanagement.helper.LocationHelper;
import com.atharva.electricityservicemanagement.platform.dto.response.*;
import com.atharva.electricityservicemanagement.platform.entity.Area;
import com.atharva.electricityservicemanagement.platform.entity.City;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.repository.AreaRepository;
import com.atharva.electricityservicemanagement.platform.repository.CityRepository;
import com.atharva.electricityservicemanagement.platform.repository.PlatformUserRepository;
import com.atharva.electricityservicemanagement.platform.repository.TenantRepository;
import com.atharva.electricityservicemanagement.tenant.enums.MeterConnectionStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.*;
import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.ACCESS_DENIED;
import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.USER_NOT_FOUND;
import static com.atharva.electricityservicemanagement.platform.constants.TenantConstants.TENANT;

@Service
@RequiredArgsConstructor
public class CityHeadService {
    private final CityHeadHelper cityHeadHelper;
    private final PlatformUserRepository platformUserRepository;
    private final TenantRepository tenantRepository;
    private final TenantSchemaResolver tenantSchemaResolver;
    private final AreaRepository areaRepository;
    private final CityRepository cityRepository;
    private final LocationHelper locationHelper;
    public PageResponse<CustomerMeterConnectionResponse> getCustomerMeterConnections(MeterConnectionStatus connectionStatus, String username, Long areaId, String tenantId, int pageNo, PlatformUsers cityHead,int size,String name,String sortDirection) {
        verifyTenant(tenantId);
        Area area=areaRepository.findById(areaId).orElseThrow(()->new NotFoundException(AREA+NOT_FOUND));
        if(!Objects.equals(area.getCity().getCityHead().getUsername(),cityHead.getUsername())){
            throw new AuthorizationException(ACCESS_DENIED);
        }
        PlatformUsers customer=platformUserRepository.findByUsername(username)
                .orElseThrow(()->new NotFoundException(USER_NOT_FOUND));

        changeTenantContext(tenantId);
        //platform and tenant areas have different ids, so they are compared by name
        List<Long> tenantAreaIds=locationHelper.findTenantAreaIds(area.getName(),List.of(area));
        return cityHeadHelper.getCustomerMeterConnections(connectionStatus,username,tenantAreaIds,pageNo,size,name,sortDirection);
    }

    public PageResponse<AllCustomerMeterConnectionResponse> getAllCustomerMeterConnections(MeterConnectionStatus connectionStatus, String cityName, String tenantId, int pageNo,PlatformUsers cityHead,int size,String name,String sortDirection) {
        verifyTenant(tenantId);

        //several cities can have this name, keep the ones of this head
        List<City> cities=cityRepository.findByName(cityName);
        if(cities.isEmpty()){
            throw new NotFoundException(CITY+" "+NOT_FOUND);
        }
        List<City> ownCities=cities.stream()
                .filter(city->Objects.equals(city.getCityHead().getUsername(),cityHead.getUsername()))
                .toList();
        if(ownCities.isEmpty()){
            throw new AuthorizationException(ACCESS_DENIED);
        }
        changeTenantContext(tenantId);
        List<Long> tenantCityIds=locationHelper.findTenantCityIds(cityName,ownCities);
        return cityHeadHelper.getAllCustomerMeterConnections(connectionStatus,tenantCityIds,pageNo,size,name,sortDirection);

    }

    private void verifyTenant(String tenantId){
        Tenant tenant=tenantRepository.findById(tenantId)
                .orElseThrow(()->new NotFoundException(TENANT+NOT_FOUND));
    }


    public PageResponse<CustomerMeterConnectionResponseForArea> getCustomerMeterConnectionsOfArea(MeterConnectionStatus connectionStatus, String areaName, String tenantId, int pageNo, PlatformUsers cityHead,int size,String name,String sortDirection) {
        verifyTenant(tenantId);
        List<Area> areas=areaRepository.findByName(areaName);
        if(areas.isEmpty()){
            throw new NotFoundException(AREA+" "+NOT_FOUND);
        }
        List<Area> ownAreas=areas.stream()
                .filter(area->Objects.equals(area.getCity().getCityHead().getUsername(),cityHead.getUsername()))
                .toList();
        if(ownAreas.isEmpty()){
            throw new AuthorizationException(ACCESS_DENIED);
        }
        changeTenantContext(tenantId);
        List<Long> tenantAreaIds=locationHelper.findTenantAreaIds(areaName,ownAreas);
        return cityHeadHelper.getCustomerMeterConnectionsOfArea(connectionStatus,tenantAreaIds,pageNo,size,name,sortDirection);
    }


    private void changeTenantContext(String tenantId){
        TenantContext.setCurrentTenant(tenantId);
        TenantContext.setCurrentSchema(tenantSchemaResolver.getTenantSchema(tenantId));
    }
}
