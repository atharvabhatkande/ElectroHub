package com.atharva.electricityservicemanagement.platform.service;

import com.atharva.electricityservicemanagement.common.config.TenantContext;
import com.atharva.electricityservicemanagement.common.config.TenantSchemaResolver;
import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AuthorizationException;
import com.atharva.electricityservicemanagement.helper.CustomerHelper;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterBillResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterResponse;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.repository.MasterCustomerRepository;
import com.atharva.electricityservicemanagement.tenant.dto.request.BillFilter;
import com.atharva.electricityservicemanagement.tenant.dto.request.ComplaintRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.ComplaintResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.CustomerDetailsResponse;
import com.atharva.electricityservicemanagement.tenant.enums.ComplaintStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.ACCESS_DENIED;



@Service
@RequiredArgsConstructor
public class MasterCustomerService {
    private final TenantSchemaResolver tenantSchemaResolver;
    private final MasterCustomerRepository masterCustomerRepository;
    private final CustomerHelper customerHelper;

    public PageResponse<CustomerMeterResponse> getProviderCustomerMeters(String tenantId, PlatformUsers customer, int page, int size, String name, String sortDirection) {
        switchToCustomerTenant(tenantId,customer);
        return customerHelper.getProviderCustomerMeters(customer.getUsername(),page,size,name,sortDirection);
    }

    public PageResponse<CustomerMeterBillResponse> getProviderCustomerMeterBills(String tenantId, PlatformUsers customer, BillFilter filter, int page, int size, String name, String sortDirection) {
        switchToCustomerTenant(tenantId,customer);
        return customerHelper.getProviderCustomerMeterBills(customer.getUsername(),filter,page,size,name,sortDirection);
    }

    public CustomerMeterBillResponse getBill(String tenantId, PlatformUsers customer, Long billId) {
        switchToCustomerTenant(tenantId,customer);
        return customerHelper.getBill(customer.getUsername(),billId);
    }

    public CustomerDetailsResponse getOwnDetails(String tenantId, PlatformUsers customer) {
        switchToCustomerTenant(tenantId,customer);
        return customerHelper.getOwnDetails(customer.getUsername());
    }

    public SingleResponse createComplaint(String tenantId, PlatformUsers customer, ComplaintRequest complaintRequest) {
        switchToCustomerTenant(tenantId,customer);
        return customerHelper.createComplaint(customer.getUsername(),complaintRequest);
    }

    public PageResponse<ComplaintResponse> getComplaints(String tenantId, PlatformUsers customer, ComplaintStatus status, int page, int size, String name, String sortDirection) {
        switchToCustomerTenant(tenantId,customer);
        return customerHelper.getComplaints(customer.getUsername(),status,page,size,name,sortDirection);
    }

    public ComplaintResponse getComplaint(String tenantId, PlatformUsers customer, Long complaintId) {
        switchToCustomerTenant(tenantId,customer);
        return customerHelper.getComplaint(customer.getUsername(),complaintId);
    }

    //the tenant id comes from the client, so check that this customer really belongs to that tenant
    private void switchToCustomerTenant(String tenantId,PlatformUsers customer){
        if(!masterCustomerRepository.existsByCustomer_IdAndTenant_Id(customer.getId(),tenantId)){
            throw new AuthorizationException(ACCESS_DENIED);
        }
        TenantContext.setCurrentSchema(tenantSchemaResolver.getTenantSchema(tenantId));
        TenantContext.setCurrentTenant(tenantId);
    }
}
