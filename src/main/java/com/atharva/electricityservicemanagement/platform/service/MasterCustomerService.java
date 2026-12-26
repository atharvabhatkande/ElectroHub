package com.atharva.electricityservicemanagement.platform.service;

import com.atharva.electricityservicemanagement.common.config.TenantContext;
import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.helper.CustomerHelper;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterBillResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.ErrorResponse;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.repository.PlatformUserRepository;
import com.atharva.electricityservicemanagement.platform.repository.TenantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.NOT_FOUND;
import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.USER_NOT_FOUND;
import static com.atharva.electricityservicemanagement.platform.constants.TenantConstants.TENANT;

@Service
@RequiredArgsConstructor
public class MasterCustomerService {
    private final TenantRepository tenantRepository;
    private final PlatformUserRepository platformUserRepository;
    private final CustomerHelper customerHelper;
    public PageResponse<CustomerMeterResponse> getProviderCustomerMeters(String tenantId, String username, int page, int size, String name, String sortDirection) {
        Tenant tenant=tenantRepository.findById(tenantId)
                .orElseThrow(()->new NotFoundException(TENANT+NOT_FOUND));

        PlatformUsers customerUser=platformUserRepository.findByUsername(username)
                .orElseThrow(()->new NotFoundException(USER_NOT_FOUND));
        switchTenant(tenant);

        return customerHelper.getProviderCustomerMeters(username,page,size,name,sortDirection);

    }

    private void switchTenant(Tenant tenant){
        TenantContext.setCurrentTenant(tenant.getId());
        TenantContext.setCurrentSchema(tenant.getSchemaName());

    }

    public PageResponse<CustomerMeterBillResponse> getProviderCustomerMeterBills(String tenantId, String username, int page, int size, String name, String sortDirection) {

        Tenant tenant=tenantRepository.findById(tenantId)
                .orElseThrow(()->new NotFoundException(TENANT+NOT_FOUND));

        PlatformUsers customerUser=platformUserRepository.findByUsername(username)
                .orElseThrow(()->new NotFoundException(USER_NOT_FOUND));
        switchTenant(tenant);

        return customerHelper.getProviderCustomerMeterBills(username,page,size,name,sortDirection);

    }
}
