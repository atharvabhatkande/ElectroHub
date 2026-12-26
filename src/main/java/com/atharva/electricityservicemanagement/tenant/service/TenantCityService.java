package com.atharva.electricityservicemanagement.tenant.service;

import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AlreadyExistException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.common.util.PageRequests;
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
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.atharva.electricityservicemanagement.tenant.constants.TenantConstants.*;

@Service
@RequiredArgsConstructor
public class TenantCityService {
    private final TenantCityRepository tenantCityRepository;
    private final TenantDistrictRepository tenantDistrictRepository;
    private final TenantStateRepository tenantStateRepository;
    private final TenantGeographyMapper tenantGeographyMapper;

    public SingleResponse addCity(TenantCityRequest tenantCityRequest) {
        TenantDistrict tenantDistrict=tenantDistrictRepository.findById(tenantCityRequest.getDistrictId())
                .orElseThrow(()->new NotFoundException(TENANT_DISTRICT+NOT_FOUND));
        if(tenantCityRepository.existsByNameIgnoreCaseAndDistrict_Id(tenantCityRequest.getCityName().trim(),tenantDistrict.getId())){
            throw new AlreadyExistException(TENANT_CITY+ALREADY_EXIST);
        }

        TenantCity newTenantCity=TenantCity.builder()
                .name(tenantCityRequest.getCityName().trim())
                .district(tenantDistrict)
                .build();

        tenantCityRepository.save(newTenantCity);

        return SingleResponse.builder().message(TENANT_CITY_CREATED)
                .id(newTenantCity.getId())
                .build();
    }

    public TenantCityResponse getCity(Long cityId) {
        TenantCity tenantCity=tenantCityRepository.findById(cityId)
                .orElseThrow(()->new NotFoundException(TENANT_CITY+NOT_FOUND));

        return tenantGeographyMapper.tenantCityResponse(tenantCity);
    }

    public TenantDistrictCityResponse getCitiesOfDistrict(Long districtId, int pageNo,int size) {
        Pageable pageable=PageRequests.of(pageNo,size);
        TenantDistrict tenantDistrict=tenantDistrictRepository.findById(districtId)
                .orElseThrow(()->new NotFoundException(TENANT_DISTRICT+NOT_FOUND));

        Page<TenantCity>tenantCities=tenantCityRepository.findByDistrict_Id(districtId,pageable);

        return tenantGeographyMapper.tenantDistrictCityResponse(tenantDistrict,tenantCities.getContent());
    }

    public TenantStateDistrictCityResponse getALlCityOfState(Long stateId, int pageNo,int size) {
        Pageable pageable=PageRequests.of(pageNo,size);

        TenantState tenantState=tenantStateRepository.findById(stateId)
                .orElseThrow(()->new NotFoundException(TENANT_STATE+NOT_FOUND));

        Page<TenantCity>tenantCities=tenantCityRepository.findByDistrict_State_Id(stateId,pageable);

        return tenantGeographyMapper.tenantStateDistrictCityResponse(tenantState,tenantCities.getContent());

    }

    public List<TenantStateDistrictCityResponse> getALlCityOfAllStates(int pageNo,int size) {
        Pageable pageable=PageRequests.of(pageNo,size);

        Page<TenantCity>tenantCities=tenantCityRepository.findAll(pageable);

        return tenantGeographyMapper.tenantStateDistrictCityResponseList(tenantCities.getContent());
    }
}
