package com.coditas.electricityservicemanagement.tenant.service;

import com.coditas.electricityservicemanagement.common.dto.response.SingleResponse;
import com.coditas.electricityservicemanagement.common.exception.AlreadyExistException;
import com.coditas.electricityservicemanagement.common.exception.NotFoundException;
import com.coditas.electricityservicemanagement.platform.dto.response.ErrorResponse;
import com.coditas.electricityservicemanagement.tenant.dto.request.TenantDistrictRequest;
import com.coditas.electricityservicemanagement.tenant.dto.response.TenantDistrictResponse;
import com.coditas.electricityservicemanagement.tenant.dto.response.TenantStateDistrictResponse;
import com.coditas.electricityservicemanagement.tenant.entity.TenantDistrict;
import com.coditas.electricityservicemanagement.tenant.entity.TenantState;
import com.coditas.electricityservicemanagement.tenant.mappers.TenantGeographyMapper;
import com.coditas.electricityservicemanagement.tenant.repository.TenantDistrictRepository;
import com.coditas.electricityservicemanagement.tenant.repository.TenantStateRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

import static com.coditas.electricityservicemanagement.tenant.constants.TenantConstants.*;

@Service
@RequiredArgsConstructor
public class TenantDistrictService {
    private final TenantDistrictRepository tenantDistrictRepository;
    private final TenantStateRepository tenantStateRepository;
    private final TenantGeographyMapper tenantGeographyMapper;

    public SingleResponse addDistrict(@Valid TenantDistrictRequest tenantDistrictRequest) {

        TenantDistrict tenantDistrict=tenantDistrictRepository.findByName(tenantDistrictRequest.getDistrictName())
                .orElse(null);
        TenantState tenantState=tenantStateRepository.findById(tenantDistrictRequest.getStateId())
                .orElseThrow(()->new NotFoundException(TENANT_STATE+NOT_FOUND));
        if(!Objects.isNull(tenantDistrict)){
            throw new AlreadyExistException(TENANT_DISTRICT+ALREADY_EXIST);
        }

        TenantDistrict newTenantDistrict=TenantDistrict.builder()
                .name(tenantDistrictRequest.getDistrictName())
                .state(tenantState)
                .build();

        tenantDistrictRepository.save(newTenantDistrict);

        return SingleResponse.builder().message(TENANT_DISTRICT_CREATED)
                .build();
    }


    public TenantDistrictResponse getDistrict(Long districtId) {
        TenantDistrict tenantDistrict=tenantDistrictRepository.findById(districtId)
                .orElseThrow(()->new NotFoundException(TENANT_DISTRICT+NOT_FOUND));

        return tenantGeographyMapper.tenantDistrictResponse(tenantDistrict);
    }

    public TenantStateDistrictResponse getALlDistrictsOfState(Long stateId,int pageNo) {
        Pageable pageable= PageRequest.of(pageNo,5);
        TenantState tenantState=tenantStateRepository.findById(stateId)
                .orElseThrow(()->new NotFoundException(TENANT_STATE+NOT_FOUND));

        Page<TenantDistrict> tenantDistricts=tenantDistrictRepository.findByState_Id(stateId,pageable);
        return tenantGeographyMapper.tenantStateDistrictResponse(tenantDistricts.getContent());
    }

    public List<TenantStateDistrictResponse> getALlDistrictsOfAllStates(int pageNo) {
        Pageable pageable= PageRequest.of(pageNo,5);
        Page<TenantState>tenantStateList=tenantStateRepository.findAll(pageable);

        Page<TenantDistrict>tenantDistricts=tenantDistrictRepository.findByStateIn(tenantStateList.getContent(),pageable);
        return tenantGeographyMapper.tenantStateDistrictResponseList(tenantDistricts.getContent());
    }
}
