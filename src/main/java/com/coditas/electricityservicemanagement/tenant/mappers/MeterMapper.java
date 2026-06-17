package com.coditas.electricityservicemanagement.tenant.mappers;

import com.coditas.electricityservicemanagement.platform.dto.response.AllCustomerMeterConnectionResponse;
import com.coditas.electricityservicemanagement.platform.dto.response.CustomerMeterConnectionResponse;
import com.coditas.electricityservicemanagement.platform.dto.response.CustomerMeterConnectionResponseForArea;
import com.coditas.electricityservicemanagement.platform.dto.response.CustomerMeterResponse;
import com.coditas.electricityservicemanagement.tenant.dto.response.CustomerAddressResponse;
import com.coditas.electricityservicemanagement.tenant.dto.response.CustomerResponse;
import com.coditas.electricityservicemanagement.tenant.dto.response.MeterInstallationResponse;
import com.coditas.electricityservicemanagement.tenant.dto.response.MeterTypeResponse;
import com.coditas.electricityservicemanagement.tenant.entity.Customer;
import com.coditas.electricityservicemanagement.tenant.entity.CustomerMeterConnection;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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


    public CustomerMeterConnectionResponse customerMeterConnectionResponse(CustomerMeterConnection customerMeterConnection){

        return CustomerMeterConnectionResponse.builder()
                .customerAddressId(customerMeterConnection.getCustomerAddress().getId())
                .customerId(customerMeterConnection.getCustomer().getId())
                .customerName(customerMeterConnection.getCustomer().getName())
                .meterType(customerMeterConnection.getMeterType().getName())
                .meterDescription(customerMeterConnection.getMeterType().getDescription())
                .customerArea(customerMeterConnection.getCustomerAddress().getTenantArea().getName())
                .build();
    }

    public List<AllCustomerMeterConnectionResponse> allCustomerMeterConnectionResponseList(List<CustomerMeterConnection> customerMeterConnectionList){
        Map<Long,List<CustomerMeterConnection>> customerMeterConnectionMap=customerMeterConnectionList.stream().collect(Collectors.groupingBy(customerMeterConnection -> customerMeterConnection.getCustomer().getId()));
        return customerMeterConnectionMap.values().stream().map(this::allCustomerMeterConnectionResponse).toList();
    }

    public AllCustomerMeterConnectionResponse allCustomerMeterConnectionResponse(List<CustomerMeterConnection>customerMeterConnections){
        Customer customer=customerMeterConnections.getFirst().getCustomer();

        List<CustomerMeterResponse>customerMeterResponses=customerMeterConnections.stream().map(this::customerMeterResponse).toList();
        return AllCustomerMeterConnectionResponse.builder()
                .customerId(customer.getId())
                .customerName(customer.getName())
                .customerEmail(customer.getUsername())
                .meters(customerMeterResponses)
                .build();
    }

    public CustomerMeterResponse customerMeterResponse(CustomerMeterConnection customerMeterConnection){
        return CustomerMeterResponse.builder()
                .meterType(customerMeterConnection.getMeterType().getName())
                .meterDescription(customerMeterConnection.getMeterType().getDescription())
                .customerArea(customerMeterConnection.getCustomerAddress().getTenantArea().getName())
                .build();
    }

    public CustomerMeterConnectionResponseForArea customerMeterConnectionResponseForArea(CustomerMeterConnection customerMeterConnection){

        return CustomerMeterConnectionResponseForArea.builder()
                .customerAddressId(customerMeterConnection.getCustomerAddress().getId())
                .customerId(customerMeterConnection.getCustomer().getId())
                .customerName(customerMeterConnection.getCustomer().getName()).
                meterType(customerMeterConnection.getMeterType().getName())
                .meterDescription(customerMeterConnection.getMeterType().getDescription())
                .build();
    }
}
