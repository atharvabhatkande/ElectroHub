package com.atharva.electricityservicemanagement.tenant.service;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AlreadyExistException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.common.util.PageRequests;
import com.atharva.electricityservicemanagement.tenant.dto.request.TenantAreaRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantAreaResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantCityAreaResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantDistrictCityAreaResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantLocationResponse;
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
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;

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
        if(tenantAreaRepository.existsByNameIgnoreCaseAndCity_Id(tenantAreaRequest.getAreaName().trim(),tenantCity.getId())){
            throw new AlreadyExistException(TENANT_AREA+ALREADY_EXIST);
        }
        TenantArea newTenantArea=TenantArea.builder()
                .name(tenantAreaRequest.getAreaName().trim())
                .city(tenantCity)
                .pincode(tenantAreaRequest.getPincode())
                .build();

        tenantAreaRepository.save(newTenantArea);
        return SingleResponse.builder()
                .message(TENANT_AREA_CREATED)
                .id(newTenantArea.getId())
                .build();

    }

    public TenantAreaResponse getArea(Long areaId) {
        TenantArea tenantArea=tenantAreaRepository.findById(areaId)
                .orElseThrow(()->new NotFoundException(TENANT_AREA+NOT_FOUND));

        return tenantGeographyMapper.tenantAreaResponse(tenantArea);
    }

    public TenantCityAreaResponse getAreaOfCity(Long cityId, int pageNo,int size) {
        Pageable pageable=PageRequests.of(pageNo,size);
        TenantCity tenantCity=tenantCityRepository.findById(cityId)
                .orElseThrow(()->new NotFoundException(TENANT_CITY+NOT_FOUND));
        Page<TenantArea>tenantAreas=tenantAreaRepository.findByCity_Id(cityId,pageable);

        return tenantGeographyMapper.tenantCityAreaResponse(tenantCity,tenantAreas.getContent());

    }

    public TenantDistrictCityAreaResponse getAreaOfDistrict(Long districtId, int pageNo,int size) {
        Pageable pageable=PageRequests.of(pageNo,size);
        TenantDistrict tenantDistrict=tenantDistrictRepository.findById(districtId)
                .orElseThrow(()->new NotFoundException(TENANT_DISTRICT+NOT_FOUND));
        Page<TenantArea>tenantAreas=tenantAreaRepository.findByCity_District_Id(districtId,pageable);

        return tenantGeographyMapper.tenantDistrictCityAreaResponse(tenantDistrict,tenantAreas.getContent());
    }

    public TenantStateDistrictCityAreaResponse getAreaOfState(Long stateId, int pageNo,int size) {
        Pageable pageable=PageRequests.of(pageNo,size);
        TenantState tenantState=tenantStateRepository.findById(stateId)
                .orElseThrow(()->new NotFoundException(TENANT_STATE+NOT_FOUND));

        Page<TenantArea>tenantAreas=tenantAreaRepository.findByCity_District_State_Id(stateId,pageable);
        return tenantGeographyMapper.tenantStateDistrictCityAreaResponse(tenantState,tenantAreas.getContent());
    }

    public List<TenantStateDistrictCityAreaResponse> getAreaOfAllState(int pageNo,int size) {
        Pageable pageable=PageRequests.of(pageNo,size);

        Page<TenantArea>tenantAreas=tenantAreaRepository.findAll(pageable);

        return tenantGeographyMapper.tenantStateDistrictCityAreaResponseList(tenantAreas.getContent());
    }

    public PageResponse<TenantLocationResponse> searchLocations(String search,int page,int size) {
        Page<TenantArea> tenantAreas=tenantAreaRepository.search(search.trim(),PageRequests.of(page,size));
        List<TenantLocationResponse> locations=tenantAreas.getContent().stream()
                .map(tenantGeographyMapper::tenantLocationResponse)
                .toList();
        return new PageResponse<>(locations,page,size,tenantAreas.getTotalElements(),tenantAreas.getTotalPages(),tenantAreas.isLast());
    }
}
