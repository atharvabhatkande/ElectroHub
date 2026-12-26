package com.atharva.electricityservicemanagement.platform.service;

import com.atharva.electricityservicemanagement.common.config.TenantContext;
import com.atharva.electricityservicemanagement.common.config.TenantSchemaResolver;
import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AuthorizationException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.helper.CityHeadHelper;
import com.atharva.electricityservicemanagement.platform.dto.response.*;
import com.atharva.electricityservicemanagement.platform.entity.Area;
import com.atharva.electricityservicemanagement.platform.entity.City;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.repository.AreaRepository;
import com.atharva.electricityservicemanagement.platform.repository.CityRepository;
import com.atharva.electricityservicemanagement.platform.repository.PlatformUserRepository;
import com.atharva.electricityservicemanagement.platform.repository.TenantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.*;
import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.UNAUTHORIZED;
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
    public PageResponse<CustomerMeterConnectionResponse> getCustomerMeterConnections(String connectionStatus, String username, Long areaId, String tenantId, int pageNo, PlatformUsers cityHead,int size,String name,String sortDirection) {
        verifyTenant(tenantId);
        Area area=areaRepository.findById(areaId).orElseThrow(()->new NotFoundException(AREA+NOT_FOUND));
        if(!Objects.equals(area.getCity().getCityHead().getUsername(),cityHead.getUsername())){
            throw new AuthorizationException(UNAUTHORIZED);
        }
        PlatformUsers customer=platformUserRepository.findByUsername(username)
                .orElseThrow(()->new NotFoundException(USER_NOT_FOUND));

        changeTenantContext(tenantId);
        return cityHeadHelper.getCustomerMeterConnections(connectionStatus,username,areaId,pageNo,size,name,sortDirection);
    }

    public PageResponse<AllCustomerMeterConnectionResponse> getAllCustomerMeterConnections(String connectionStatus, String cityName, String tenantId, int pageNo,PlatformUsers cityHead,int size,String name,String sortDirection) {
        verifyTenant(tenantId);

        City city=cityRepository.findByName(cityName)
                .orElseThrow(()->new NotFoundException(CITY+NOT_FOUND));

        if(!Objects.equals(city.getCityHead().getUsername(),cityHead.getUsername())){
            throw new AuthorizationException(UNAUTHORIZED);
        }
        changeTenantContext(tenantId);

        return cityHeadHelper.getAllCustomerMeterConnections(connectionStatus,cityName,pageNo,size,name,sortDirection);

    }

    private void verifyTenant(String tenantId){
        Tenant tenant=tenantRepository.findById(tenantId)
                .orElseThrow(()->new NotFoundException(TENANT+NOT_FOUND));
    }


    public PageResponse<CustomerMeterConnectionResponseForArea> getCustomerMeterConnectionsOfArea(String connectionStatus, String areaName, String tenantId, int pageNo, PlatformUsers cityHead,int size,String name,String sortDirection) {
        verifyTenant(tenantId);
        Area area=areaRepository.findByName(areaName).orElseThrow(()->new NotFoundException(AREA+NOT_FOUND));
        if(!Objects.equals(area.getCity().getCityHead().getUsername(),cityHead.getUsername())){
            throw new AuthorizationException(UNAUTHORIZED);
        }
        changeTenantContext(tenantId);
        return cityHeadHelper.getCustomerMeterConnectionsOfArea(connectionStatus,areaName,pageNo,size,name,sortDirection);
    }


    private void changeTenantContext(String tenantId){
        TenantContext.setCurrentTenant(tenantId);
        TenantContext.setCurrentSchema(tenantSchemaResolver.getTenantSchema(tenantId));
    }
}
