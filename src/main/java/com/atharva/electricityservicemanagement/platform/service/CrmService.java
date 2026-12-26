package com.atharva.electricityservicemanagement.platform.service;

import com.atharva.electricityservicemanagement.common.config.TenantContext;
import com.atharva.electricityservicemanagement.common.config.TenantSchemaResolver;
import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AuthorizationException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.helper.CrmHelper;
import com.atharva.electricityservicemanagement.platform.dto.request.CustomerOnBoardRequest;
import com.atharva.electricityservicemanagement.platform.dto.response.CrmMeterDetailsResponse;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import com.atharva.electricityservicemanagement.platform.repository.TenantRepository;
import com.atharva.electricityservicemanagement.tenant.dto.request.CustomerUpdateRequest;
import com.atharva.electricityservicemanagement.tenant.dto.request.MeterConnectionRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.CustomerDetailsResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.CustomerResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantLocationResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.ACCESS_DENIED;
import static com.atharva.electricityservicemanagement.platform.constants.TenantConstants.NOT_FOUND;
import static com.atharva.electricityservicemanagement.platform.constants.TenantConstants.TENANT;

//The methods switch to the schema of a tenant, so they must not be @Transactional: a transaction keeps its first schema
@Service
@RequiredArgsConstructor
public class CrmService {
    private final StaffService staffService;
    private final TenantSchemaResolver tenantSchemaResolver;
    private final TenantRepository tenantRepository;
    private final CrmHelper crmHelper;

    public SingleResponse addCustomer(CustomerOnBoardRequest customerOnBoardRequest,PlatformUsers platformUser) {
        String tenantId=customerOnBoardRequest.getTenantId();
        Tenant tenant=tenantRepository.findById(tenantId)
                .orElseThrow(()->new NotFoundException(TENANT+" "+NOT_FOUND));
        getCustomerFilter(tenantId,platformUser);
        PlatformUsers customer=staffService.getActiveUserWithRole(customerOnBoardRequest.getUsername(),RoleType.CUSTOMER);
        switchToTenant(tenantId);
        return crmHelper.addCustomer(customerOnBoardRequest,customer,tenant,platformUser.getId());
    }

    public PageResponse<CustomerResponse> getCustomers(String tenantId,String search,Long cityId,Long areaId,int page,int size,String name,String sortDirection,PlatformUsers platformUser) {
        Long userId=getCustomerFilter(tenantId,platformUser);
        switchToTenant(tenantId);
        return crmHelper.getCustomers(search,cityId,areaId,page,size,name,sortDirection,userId);
    }

    public CustomerDetailsResponse getCustomer(String tenantId,Long customerId,PlatformUsers platformUser) {
        Long userId=getCustomerFilter(tenantId,platformUser);
        switchToTenant(tenantId);
        return crmHelper.getCustomer(customerId,userId);
    }

    public SingleResponse updateCustomer(String tenantId,Long customerId,CustomerUpdateRequest customerUpdateRequest,PlatformUsers platformUser) {
        Long userId=getCustomerFilter(tenantId,platformUser);
        switchToTenant(tenantId);
        return crmHelper.updateCustomer(customerId,customerUpdateRequest,userId);
    }

    public SingleResponse createMeterConnection(MeterConnectionRequest meterConnectionRequest,PlatformUsers platformUser) {
        Long userId=getCustomerFilter(meterConnectionRequest.getTenantId(),platformUser);
        switchToTenant(meterConnectionRequest.getTenantId());
        return crmHelper.createMeterConnection(meterConnectionRequest,userId);
    }

    //rates and locations are needed to compare providers, so every CRM agent may read them for every active tenant
    public PageResponse<CrmMeterDetailsResponse> getMeterDetails(String tenantId,int page,int size,String name,String sortDirection) {
        switchToTenant(tenantId);
        return crmHelper.getMeterDetailsForCrm(page,size,name,sortDirection);
    }

    public PageResponse<TenantLocationResponse> searchLocations(String tenantId,String search,int page,int size) {
        switchToTenant(tenantId);
        return crmHelper.searchLocations(search,page,size);
    }

    /**
     * Returns null if the user may see every customer of the tenant, otherwise the user's id.
     * With an id, CustomerRepository shows only customers this user added, or who live in a location they head.
     */
    private Long getCustomerFilter(String tenantId,PlatformUsers platformUser) {
        RoleType highestRole=RoleType.getHighestPriorityRole(platformUser.getRoles());
        if(highestRole==RoleType.SUPER_ADMIN || highestRole==RoleType.MANAGEMENT){
            return null;
        }
        if(highestRole==RoleType.SALES){
            if(!tenantRepository.isTenantOfSalesUser(tenantId,platformUser.getId())){
                throw new AuthorizationException(ACCESS_DENIED);
            }
            return null;
        }
        return platformUser.getId();
    }

    private void switchToTenant(String tenantId) {
        //refuses an unknown or inactive tenant
        TenantContext.setCurrentSchema(tenantSchemaResolver.getTenantSchema(tenantId));
        TenantContext.setCurrentTenant(tenantId);
    }
}
