package com.atharva.electricityservicemanagement.tenant.mappers;

import com.atharva.electricityservicemanagement.platform.dto.response.*;
import com.atharva.electricityservicemanagement.tenant.dto.response.CustomerAddressResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.CustomerResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.MeterInstallationResponse;
import com.atharva.electricityservicemanagement.tenant.entity.Customer;
import com.atharva.electricityservicemanagement.tenant.entity.CustomerMeterConnection;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class MeterMapper {
    private final MeterTypeMapper meterTypeMapper;
    public MeterInstallationResponse meterInstallationResponse(CustomerMeterConnection customerMeterConnection){

        return MeterInstallationResponse.builder()
                .connectionId(customerMeterConnection.getId())
                .customerResponse(CustomerResponse.builder()
                        .customerId(customerMeterConnection.getCustomer().getId())
                        .customerName(customerMeterConnection.getCustomer().getName())
                        .customerEmail(customerMeterConnection.getCustomer().getUsername())
                        .mobileNo(customerMeterConnection.getCustomer().getMobileNo())
                        .active(!Boolean.FALSE.equals(customerMeterConnection.getCustomer().getIsActive()))
                        .build())
                .meterTypeResponse(meterTypeMapper.meterTypeResponse(customerMeterConnection.getMeterType()))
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
                .customerMeterConnectionId(customerMeterConnection.getId())
                .customerEmail(customerMeterConnection.getCustomer().getUsername())
                .meterTypeId(customerMeterConnection.getMeterType().getId())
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
                .customerName(customer.getName())
                .customerEmail(customer.getUsername())
                .meters(customerMeterResponses)
                .build();
    }

    public CustomerMeterResponse customerMeterResponse(CustomerMeterConnection customerMeterConnection){
        return CustomerMeterResponse.builder()
                .customerMeterConnectionId(customerMeterConnection.getId())
                .meterType(customerMeterConnection.getMeterType().getName())
                .meterTypeId(customerMeterConnection.getMeterType().getId())
                .meterDescription(customerMeterConnection.getMeterType().getDescription())
                .customerArea(customerMeterConnection.getCustomerAddress().getTenantArea().getName())
                .build();
    }

    public CustomerMeterConnectionResponseForArea customerMeterConnectionResponseForArea(CustomerMeterConnection customerMeterConnection){

        return CustomerMeterConnectionResponseForArea.builder()
                .customerMeterConnectionId(customerMeterConnection.getId())
                .customerEmail(customerMeterConnection.getCustomer().getUsername()).
                meterType(customerMeterConnection.getMeterType().getName())
                .meterTypeId(customerMeterConnection.getMeterType().getId())
                .meterDescription(customerMeterConnection.getMeterType().getDescription())
                .build();
    }

    public CustomerDetailsForInstallation customerDetailsForInstallation(CustomerMeterConnection customerMeterConnection,Long customerMeterConnectionRequestId){

        return CustomerDetailsForInstallation.builder()
                .meterConnectionRequestId(customerMeterConnectionRequestId)
                .meterConnectionId(customerMeterConnection.getId())
                .customerName(customerMeterConnection.getCustomer().getName()).
                customerEmail(customerMeterConnection.getCustomer().getUsername())
                .meterType(customerMeterConnection.getMeterType().getName())
                .address(CustomerAddressResponse.builder()
                        .state(customerMeterConnection.getCustomerAddress().getTenantState().getName())
                        .district(customerMeterConnection.getCustomerAddress().getTenantDistrict().getName())
                        .city(customerMeterConnection.getCustomerAddress().getTenantCity().getName())
                        .area(customerMeterConnection.getCustomerAddress().getTenantArea().getName())
                        .pincode(customerMeterConnection.getCustomerAddress().getTenantArea().getPincode())
                        .addressLine(customerMeterConnection.getCustomerAddress().getAddressLine())
                        .build()).build();
    }
}
