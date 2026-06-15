package com.coditas.electricityservicemanagement.tenant.service;

import com.coditas.electricityservicemanagement.common.dto.response.SingleResponse;
import com.coditas.electricityservicemanagement.common.exception.AlreadyExistException;
import com.coditas.electricityservicemanagement.common.exception.NotFoundException;
import com.coditas.electricityservicemanagement.platform.dto.response.ErrorResponse;
import com.coditas.electricityservicemanagement.tenant.dto.request.TenantAreaRequest;
import com.coditas.electricityservicemanagement.tenant.dto.response.TenantAreaResponse;
import com.coditas.electricityservicemanagement.tenant.dto.response.TenantCityAreaResponse;
import com.coditas.electricityservicemanagement.tenant.dto.response.TenantDistrictCityAreaResponse;
import com.coditas.electricityservicemanagement.tenant.dto.response.TenantStateDistrictCityAreaResponse;
import com.coditas.electricityservicemanagement.tenant.entity.TenantArea;
import com.coditas.electricityservicemanagement.tenant.entity.TenantCity;
import com.coditas.electricityservicemanagement.tenant.entity.TenantDistrict;
import com.coditas.electricityservicemanagement.tenant.entity.TenantState;
import com.coditas.electricityservicemanagement.tenant.mappers.TenantGeographyMapper;
import com.coditas.electricityservicemanagement.tenant.repository.TenantAreaRepository;
import com.coditas.electricityservicemanagement.tenant.repository.TenantCityRepository;
import com.coditas.electricityservicemanagement.tenant.repository.TenantDistrictRepository;
import com.coditas.electricityservicemanagement.tenant.repository.TenantStateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

import static com.coditas.electricityservicemanagement.common.constants.ValidationConstants.ALREADY_EXIST;
import static com.coditas.electricityservicemanagement.tenant.constants.TenantConstants.*;

@Service
@RequiredArgsConstructor
public class TenantAreaService {

    private final TenantAreaRepository tenantAreaRepository;
    private final TenantCityRepository tenantCityRepository;
    private final TenantDistrictRepository tenantDistrictRepository;
    private final TenantStateRepository tenantStateRepository;
    private final TenantGeographyMapper tenantGeographyMapper;

    public SingleResponse addArea(TenantAreaRequest tenantAreaRequest) {
        TenantCity tenantCity=tenantCityRepository.findById(tenantAreaRequest.getCityId())
                .orElseThrow(()->new NotFoundException(TENANT_CITY+NOT_FOUND));
        TenantArea tenantArea=tenantAreaRepository.findByName(tenantAreaRequest.getAreaName())
                .orElse(null);
        if(!Objects.isNull(tenantArea)){
            throw new AlreadyExistException(TENANT_AREA+ALREADY_EXIST);
        }
        TenantArea newTenantArea=TenantArea.builder()
                .name(tenantAreaRequest.getAreaName())
                .city(tenantCity)
                .pincode(tenantAreaRequest.getPincode())
                .build();

        tenantAreaRepository.save(newTenantArea);
        return SingleResponse.builder()
                .message(TENANT_AREA_CREATED)
                .build();

    }

    public TenantAreaResponse getArea(Long areaId) {
        TenantArea tenantArea=tenantAreaRepository.findById(areaId)
                .orElseThrow(()->new NotFoundException(TENANT_AREA+NOT_FOUND));

        return tenantGeographyMapper.tenantAreaResponse(tenantArea);
    }

    public TenantCityAreaResponse getAreaOfCity(Long cityId, int pageNo) {
        Pageable pageable= PageRequest.of(pageNo,5);
        TenantCity tenantCity=tenantCityRepository.findById(cityId)
                .orElseThrow(()->new NotFoundException(TENANT_CITY+NOT_FOUND));
        Page<TenantArea>tenantAreas=tenantAreaRepository.findByCity_Id(cityId,pageable);

        return tenantGeographyMapper.tenantCityAreaResponse(tenantAreas.getContent());

    }

    public TenantDistrictCityAreaResponse getAreaOfDistrict(Long districtId, int pageNo) {
        Pageable pageable= PageRequest.of(pageNo,5);
        TenantDistrict tenantDistrict=tenantDistrictRepository.findById(districtId)
                .orElseThrow(()->new NotFoundException(TENANT_DISTRICT+NOT_FOUND));
        Page<TenantCity>tenantCities=tenantCityRepository.findByDistrict_Id(districtId,pageable);

        Page<TenantArea>tenantAreas=tenantAreaRepository.findByCityIn(tenantCities.getContent(),pageable);

        return tenantGeographyMapper.tenantDistrictCityAreaResponse(tenantAreas.getContent());
    }

    public TenantStateDistrictCityAreaResponse getAreaOfState(Long stateId, int pageNo) {
        Pageable pageable= PageRequest.of(pageNo,5);
        TenantState tenantState=tenantStateRepository.findById(stateId)
                .orElseThrow(()->new NotFoundException(TENANT_STATE+NOT_FOUND));

        Page<TenantDistrict>tenantDistricts=tenantDistrictRepository.findByState_Id(stateId,pageable);
        Page<TenantCity>tenantCities=tenantCityRepository.findByDistrictIn(tenantDistricts.getContent(),pageable);

        Page<TenantArea>tenantAreas=tenantAreaRepository.findByCityIn(tenantCities.getContent(),pageable);
        return tenantGeographyMapper.tenantStateDistrictCityAreaResponse(tenantAreas.getContent());
    }

    public List<TenantStateDistrictCityAreaResponse> getAreaOfAllState(int pageNo) {
        Pageable pageable= PageRequest.of(pageNo,5);

        Page<TenantState>tenantStates=tenantStateRepository.findAll(pageable);
        Page<TenantDistrict>tenantDistricts=tenantDistrictRepository.findByStateIn(tenantStates.getContent(),pageable);
        Page<TenantCity>tenantCities=tenantCityRepository.findByDistrictIn(tenantDistricts.getContent(),pageable);
        Page<TenantArea>tenantAreas=tenantAreaRepository.findByCityIn(tenantCities.getContent(),pageable);

        return tenantGeographyMapper.tenantStateDistrictCityAreaResponseList(tenantAreas.getContent());
    }
}
