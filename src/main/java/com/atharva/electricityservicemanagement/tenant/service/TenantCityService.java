package com.atharva.electricityservicemanagement.tenant.service;

import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AlreadyExistException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.platform.dto.response.ErrorResponse;
import com.atharva.electricityservicemanagement.tenant.dto.request.TenantCityRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantCityResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantDistrictCityResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantStateDistrictCityResponse;
import com.atharva.electricityservicemanagement.tenant.entity.TenantCity;
import com.atharva.electricityservicemanagement.tenant.entity.TenantDistrict;
import com.atharva.electricityservicemanagement.tenant.entity.TenantState;
import com.atharva.electricityservicemanagement.tenant.mappers.TenantGeographyMapper;
import com.atharva.electricityservicemanagement.tenant.repository.TenantCityRepository;
import com.atharva.electricityservicemanagement.tenant.repository.TenantDistrictRepository;
import com.atharva.electricityservicemanagement.tenant.repository.TenantStateRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

import static com.atharva.electricityservicemanagement.tenant.constants.TenantConstants.*;

@Service
@RequiredArgsConstructor
public class TenantCityService {
    private final TenantCityRepository tenantCityRepository;
    private final TenantDistrictRepository tenantDistrictRepository;
    private final TenantStateRepository tenantStateRepository;
    private final TenantGeographyMapper tenantGeographyMapper;

    public SingleResponse addCity(TenantCityRequest tenantCityRequest) {
        TenantCity tenantCity=tenantCityRepository.findByName(tenantCityRequest.getCityName()).orElse(null);
        TenantDistrict tenantDistrict=tenantDistrictRepository.findById(tenantCityRequest.getDistrictId())
                .orElseThrow(()->new NotFoundException(TENANT_DISTRICT+NOT_FOUND));
        if(!Objects.isNull(tenantCity)){
            throw new AlreadyExistException(TENANT_CITY+ALREADY_EXIST);
        }

        TenantCity newTenantCity=TenantCity.builder()
                .name(tenantCityRequest.getCityName())
                .district(tenantDistrict)
                .build();

        tenantCityRepository.save(newTenantCity);

        return SingleResponse.builder().message(TENANT_CITY_CREATED)
                .build();
    }

    public TenantCityResponse getCity(Long cityId) {
        TenantCity tenantCity=tenantCityRepository.findById(cityId)
                .orElseThrow(()->new NotFoundException(TENANT_CITY+NOT_FOUND));

        return tenantGeographyMapper.tenantCityResponse(tenantCity);
    }

    public TenantDistrictCityResponse getCitiesOfDistrict(Long districtId, int pageNo) {
        Pageable pageable= PageRequest.of(pageNo,5);
        TenantDistrict tenantDistrict=tenantDistrictRepository.findById(districtId)
                .orElseThrow(()->new NotFoundException(TENANT_DISTRICT+NOT_FOUND));

        Page<TenantCity>tenantCities=tenantCityRepository.findByDistrict_Id(districtId,pageable);

        return tenantGeographyMapper.tenantDistrictCityResponse(tenantCities.getContent());
    }

    public TenantStateDistrictCityResponse getALlCityOfState(Long stateId, int pageNo) {
        Pageable pageable= PageRequest.of(pageNo,5);

        TenantState tenantState=tenantStateRepository.findById(stateId)
                .orElseThrow(()->new NotFoundException(TENANT_STATE+NOT_FOUND));

        Page<TenantDistrict>tenantDistricts=tenantDistrictRepository.findByState_Id(stateId,pageable);
        Page<TenantCity>tenantCities=tenantCityRepository.findByDistrictIn(tenantDistricts.getContent(),pageable);

        return tenantGeographyMapper.tenantStateDistrictCityResponse(tenantCities.getContent());

    }

    public List<TenantStateDistrictCityResponse> getALlCityOfAllStates(int pageNo) {
        Pageable pageable= PageRequest.of(pageNo,5);

        Page<TenantState>tenantStates=tenantStateRepository.findAll(pageable);
        Page<TenantDistrict>tenantDistricts=tenantDistrictRepository.findByStateIn(tenantStates.getContent(),pageable);
        Page<TenantCity>tenantCities=tenantCityRepository.findByDistrictIn(tenantDistricts.getContent(),pageable);

        return tenantGeographyMapper.tenantStateDistrictCityResponseList(tenantCities.getContent());
    }
}
