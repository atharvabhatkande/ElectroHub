package com.coditas.electricityservicemanagement.platform.service;

import com.coditas.electricityservicemanagement.common.config.TenantContext;
import com.coditas.electricityservicemanagement.common.config.TenantSchemaResolver;
import com.coditas.electricityservicemanagement.common.dto.response.PageResponse;
import com.coditas.electricityservicemanagement.common.dto.response.SingleResponse;
import com.coditas.electricityservicemanagement.common.exception.AuthorizationException;
import com.coditas.electricityservicemanagement.common.exception.NotFoundException;
import com.coditas.electricityservicemanagement.helper.TechnicianHelper;
import com.coditas.electricityservicemanagement.platform.dto.response.CustomerDetailsForInstallation;
import com.coditas.electricityservicemanagement.platform.entity.CustomerMeterConnectionRequest;
import com.coditas.electricityservicemanagement.platform.entity.PlatformUsers;
import com.coditas.electricityservicemanagement.platform.entity.Tenant;
import com.coditas.electricityservicemanagement.platform.enums.RoleType;
import com.coditas.electricityservicemanagement.platform.repository.CustomerMeterConnectionRequestRepository;
import com.coditas.electricityservicemanagement.platform.repository.PlatformUserRepository;
import com.coditas.electricityservicemanagement.platform.repository.TenantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

import static com.coditas.electricityservicemanagement.common.constants.ValidationConstants.*;
import static com.coditas.electricityservicemanagement.platform.constants.AuthConstants.UNAUTHORIZED;
import static com.coditas.electricityservicemanagement.platform.constants.TenantConstants.TENANT;
import static com.coditas.electricityservicemanagement.platform.enums.RoleType.TECHNICIAN;
import static com.coditas.electricityservicemanagement.platform.enums.RoleType.getHighestPriorityRole;

@Service
@RequiredArgsConstructor
public class TechnicianService {
    private final PlatformUserRepository platformUserRepository;
    private final CustomerMeterConnectionRequestRepository customerMeterConnectionRequestRepository;
    private final TechnicianHelper technicianHelper;
    private final TenantSchemaResolver tenantSchemaResolver;
    private final TenantRepository tenantRepository;


    public PageResponse<CustomerDetailsForInstallation> getMetersAssigned(Long technicianId, PlatformUsers platformUser, String tenantId,int page,int size,String name,String sortDirection) {
        PlatformUsers technician=platformUserRepository.findById(technicianId)
                .orElseThrow(()->new NotFoundException(TECHNICIAN+NOT_FOUND));

        Tenant tenant=tenantRepository.findById(tenantId)
                .orElseThrow(()->new NotFoundException(TENANT+NOT_FOUND));

        RoleType higherRole=getHighestPriorityRole(platformUser.getRoles());

        if(higherRole== TECHNICIAN && !platformUser.getId().equals(technicianId)){
            throw new AuthorizationException(UNAUTHORIZED);
        }
        TenantContext.setCurrentSchema(tenantSchemaResolver.getTenantSchema(tenantId));

        Sort sort =  sortDirection.equalsIgnoreCase("asc")
                ?Sort.by(name).ascending()
                : Sort.by(name).descending();
        Pageable pageable= PageRequest.of(page,size,sort);
        Page<CustomerMeterConnectionRequest> customerMeterConnectionRequest=customerMeterConnectionRequestRepository.findByTechnician_IdAndTenantId(technician.getId(),tenantId,pageable);
        List<CustomerDetailsForInstallation>customerDetailsForInstallations= customerMeterConnectionRequest.stream().map(customerMeterConnectionRequest1 -> technicianHelper.getCustomerDetailsForInstallation(customerMeterConnectionRequest1.getCustomerMeterConnectionId(),customerMeterConnectionRequest1.getId())).toList();

        return new PageResponse<>(customerDetailsForInstallations,page,size,customerMeterConnectionRequest.getTotalElements(),customerMeterConnectionRequest.getTotalPages(),customerMeterConnectionRequest.isLast());

    }

    public SingleResponse installMeter(Long customerMeterConnectionRequestId, PlatformUsers technician, String tenantId) {
        CustomerMeterConnectionRequest customerMeterConnectionRequest=customerMeterConnectionRequestRepository
                .findById(customerMeterConnectionRequestId).orElseThrow(()->new NotFoundException(METER_CONNECTION_REQUEST_NOT_FOUND));
        Tenant tenant=tenantRepository.findById(tenantId)
                .orElseThrow(()->new NotFoundException(TENANT+NOT_FOUND));

        if(!Objects.equals(technician.getUsername(),customerMeterConnectionRequest.getTechnician().getUsername())){
            throw new AuthorizationException(UNAUTHORIZED);
        }

        TenantContext.setCurrentTenant(tenantId);
        TenantContext.setCurrentSchema(tenantSchemaResolver.getTenantSchema(tenantId));
        return technicianHelper.helpInstallMeter(customerMeterConnectionRequest.getCustomerMeterConnectionId(),technician.getId());
    }
}
