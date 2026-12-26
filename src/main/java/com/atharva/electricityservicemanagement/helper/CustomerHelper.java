package com.atharva.electricityservicemanagement.helper;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterBillResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterResponse;
import com.atharva.electricityservicemanagement.tenant.service.BillingService;
import com.atharva.electricityservicemanagement.tenant.service.CustomerMeterService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CustomerHelper {
    private final CustomerMeterService customerMeterService;
    private final BillingService billingService;

    public PageResponse<CustomerMeterResponse> getProviderCustomerMeters(String username, int page, int size, String name, String sortDirection) {
        return customerMeterService.getProviderCustomerMeters(username,page,size,name,sortDirection);
    }

    public PageResponse<CustomerMeterBillResponse> getProviderCustomerMeterBills(String username, int page, int size, String name, String sortDirection) {
        return billingService.getProviderCustomerMeterBills(username,page,size,name,sortDirection);
    }
}
