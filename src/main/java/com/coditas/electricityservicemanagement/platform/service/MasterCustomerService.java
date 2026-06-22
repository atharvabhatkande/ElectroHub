package com.coditas.electricityservicemanagement.platform.service;

import com.coditas.electricityservicemanagement.common.config.TenantContext;
import com.coditas.electricityservicemanagement.common.dto.response.PageResponse;
import com.coditas.electricityservicemanagement.common.exception.NotFoundException;
import com.coditas.electricityservicemanagement.helper.CustomerHelper;
import com.coditas.electricityservicemanagement.platform.dto.response.CustomerMeterBillResponse;
import com.coditas.electricityservicemanagement.platform.dto.response.CustomerMeterResponse;
import com.coditas.electricityservicemanagement.platform.dto.response.ErrorResponse;
import com.coditas.electricityservicemanagement.platform.entity.PlatformUsers;
import com.coditas.electricityservicemanagement.platform.entity.Tenant;
import com.coditas.electricityservicemanagement.platform.repository.PlatformUserRepository;
import com.coditas.electricityservicemanagement.platform.repository.TenantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.coditas.electricityservicemanagement.common.constants.ValidationConstants.NOT_FOUND;
import static com.coditas.electricityservicemanagement.platform.constants.AuthConstants.USER_NOT_FOUND;
import static com.coditas.electricityservicemanagement.platform.constants.TenantConstants.TENANT;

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
