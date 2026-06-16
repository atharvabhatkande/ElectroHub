package com.coditas.electricityservicemanagement.tenant.mappers;

import com.coditas.electricityservicemanagement.tenant.dto.response.CustomerAddressResponse;
import com.coditas.electricityservicemanagement.tenant.dto.response.CustomerResponse;
import com.coditas.electricityservicemanagement.tenant.dto.response.MeterInstallationResponse;
import com.coditas.electricityservicemanagement.tenant.dto.response.MeterTypeResponse;
import com.coditas.electricityservicemanagement.tenant.entity.CustomerMeterConnection;
import org.springframework.stereotype.Component;

@Component
public class MeterMapper {
    public MeterInstallationResponse meterInstallationResponse(CustomerMeterConnection customerMeterConnection){

        return MeterInstallationResponse.builder()
                .customerResponse(CustomerResponse.builder()
                        .customerId(customerMeterConnection.getCustomer().getId())
                        .customerName(customerMeterConnection.getCustomer().getName())
                        .customerEmail(customerMeterConnection.getCustomer().getUsername())
                        .build())
                .meterTypeResponse(MeterTypeResponse.builder()
                        .meterTypeName(customerMeterConnection.getMeterType().getName())
                        .description(customerMeterConnection.getMeterType().getDescription())
                        .build())
                .connectionStatus(customerMeterConnection.getConnectionStatus())
                .customerAddressResponse(CustomerAddressResponse.builder()
                        .state(customerMeterConnection.getCustomerAddress().getTenantState().getName())
                        .district(customerMeterConnection.getCustomerAddress().getTenantDistrict().getName())
                        .city(customerMeterConnection.getCustomerAddress().getTenantCity().getName())
                        .area(customerMeterConnection.getCustomerAddress().getTenantArea().getName())
                        .pincode(customerMeterConnection.getCustomerAddress().getTenantArea().getPincode())
                        .build())
                .build();
    }
}
