package com.atharva.electricityservicemanagement.helper;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.platform.dto.request.CustomerOnBoardRequest;
import com.atharva.electricityservicemanagement.platform.dto.response.CrmMeterDetailsResponse;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.tenant.dto.request.CustomerUpdateRequest;
import com.atharva.electricityservicemanagement.tenant.dto.request.MeterConnectionRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.CustomerDetailsResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.CustomerResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantLocationResponse;
import com.atharva.electricityservicemanagement.tenant.service.CustomerService;
import com.atharva.electricityservicemanagement.tenant.service.MeterConnectionService;
import com.atharva.electricityservicemanagement.tenant.service.MeterTypeService;
import com.atharva.electricityservicemanagement.tenant.service.TenantAreaService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CrmHelper {
    private final CustomerService customerService;
    private final MeterTypeService meterTypeService;
    private final MeterConnectionService meterConnectionService;
    private final TenantAreaService tenantAreaService;

    public SingleResponse addCustomer(CustomerOnBoardRequest customerOnBoardRequest,PlatformUsers customer,Tenant tenant,Long addedBy){
        return customerService.addCustomer(customerOnBoardRequest,customer,tenant,addedBy);
    }

    public PageResponse<CustomerResponse> getCustomers(String search,Long cityId,Long areaId,int page,int size,String name,String sortDirection,Long userId){
        return customerService.getCustomers(search,cityId,areaId,page,size,name,sortDirection,userId);
    }

    public CustomerDetailsResponse getCustomer(Long customerId,Long userId){
        return customerService.getCustomer(customerId,userId);
    }

    public SingleResponse updateCustomer(Long customerId,CustomerUpdateRequest customerUpdateRequest,Long userId){
        return customerService.updateCustomer(customerId,customerUpdateRequest,userId);
    }

    public PageResponse<TenantLocationResponse> searchLocations(String search,int page,int size){
        return tenantAreaService.searchLocations(search,page,size);
    }

    public PageResponse<CrmMeterDetailsResponse> getMeterDetailsForCrm(int page,int size,String name,String sortDirection){
        return meterTypeService.getMeterDetailsForCrm(page,size,name,sortDirection);
    }

    public SingleResponse createMeterConnection(MeterConnectionRequest meterConnectionRequest,Long userId) {
        customerService.verifyAccess(meterConnectionRequest.getCustomerEmail(),userId);
        return meterConnectionService.createMeterConnection(meterConnectionRequest);
    }
}
