package com.coditas.electricityservicemanagement.helper;

import com.coditas.electricityservicemanagement.common.dto.response.SingleResponse;
import com.coditas.electricityservicemanagement.platform.dto.response.CustomerDetailsForInstallation;

import com.coditas.electricityservicemanagement.tenant.service.CustomerMeterService;
import com.coditas.electricityservicemanagement.tenant.service.MeterConnectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;


@Component
@RequiredArgsConstructor
public class TechnicianHelper {
    private final MeterConnectionService meterConnectionService;
    private final CustomerMeterService customerMeterService;

    public CustomerDetailsForInstallation getCustomerDetailsForInstallation(Long customerMeterConnectionId,Long customerMeterConnectionRequestId){
        return meterConnectionService.getCustomerDetailsForInstallation(customerMeterConnectionId,customerMeterConnectionRequestId);
    }

    public SingleResponse helpInstallMeter(Long customerMeterConnectionId, Long technicianId) {
        return customerMeterService.installCustomerMeter(customerMeterConnectionId,technicianId);
    }
}
