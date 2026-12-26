package com.atharva.electricityservicemanagement.tenant.service;

import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AlreadyExistException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.common.util.PageRequests;
import com.atharva.electricityservicemanagement.tenant.dto.request.TenantStateRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantStateResponse;
import com.atharva.electricityservicemanagement.tenant.entity.TenantState;
import com.atharva.electricityservicemanagement.tenant.mappers.TenantGeographyMapper;
import com.atharva.electricityservicemanagement.tenant.repository.TenantStateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.atharva.electricityservicemanagement.tenant.constants.TenantConstants.*;

@Service
@RequiredArgsConstructor
public class TenantStateService {

    private final TenantStateRepository tenantStateRepository;
    private final TenantGeographyMapper tenantGeographyMapper;

    public SingleResponse addState(TenantStateRequest stateRequest) {

        if(tenantStateRepository.existsByNameIgnoreCase(stateRequest.getStateName().trim())){
            throw new AlreadyExistException(TENANT_STATE+ALREADY_EXIST);
        }

        TenantState newTenantState=TenantState.builder()
                .name(stateRequest.getStateName().trim())
                .build();

        tenantStateRepository.save(newTenantState);

        return SingleResponse.builder()
                .message(TENANT_STATE_CREATED)
                .id(newTenantState.getId())
                .build();

    }

    public TenantStateResponse getState(Long stateId) {

        TenantState tenantState=tenantStateRepository.findById(stateId)
                .orElseThrow(()->new NotFoundException(TENANT_STATE+NOT_FOUND));

        return tenantGeographyMapper.tenantStateResponse(tenantState);
    }


    public List<TenantStateResponse> getAllStates(int pageNo,int size) {
        Pageable pageable=PageRequests.of(pageNo,size);
        Page<TenantState> tenantStateList=tenantStateRepository.findAll(pageable);

        return tenantStateList
                .stream()
                .map(tenantGeographyMapper::tenantStateResponse)
                .toList();
    }
}
