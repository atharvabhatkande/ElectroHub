package com.atharva.electricityservicemanagement.tenant.service;

import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AlreadyExistException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.platform.dto.response.ErrorResponse;
import com.atharva.electricityservicemanagement.tenant.dto.request.TenantAreaRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantAreaResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantCityAreaResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantDistrictCityAreaResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantStateDistrictCityAreaResponse;
import com.atharva.electricityservicemanagement.tenant.entity.TenantArea;
import com.atharva.electricityservicemanagement.tenant.entity.TenantCity;
import com.atharva.electricityservicemanagement.tenant.entity.TenantDistrict;
import com.atharva.electricityservicemanagement.tenant.entity.TenantState;
import com.atharva.electricityservicemanagement.tenant.mappers.TenantGeographyMapper;
import com.atharva.electricityservicemanagement.tenant.repository.TenantAreaRepository;
import com.atharva.electricityservicemanagement.tenant.repository.TenantCityRepository;
import com.atharva.electricityservicemanagement.tenant.repository.TenantDistrictRepository;
import com.atharva.electricityservicemanagement.tenant.repository.TenantStateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.ALREADY_EXIST;
import static com.atharva.electricityservicemanagement.tenant.constants.TenantConstants.*;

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
