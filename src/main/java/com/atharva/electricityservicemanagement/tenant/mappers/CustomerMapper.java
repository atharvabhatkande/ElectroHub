package com.atharva.electricityservicemanagement.tenant.mappers;

import com.atharva.electricityservicemanagement.tenant.dto.response.CustomerAddressResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.CustomerConnectionResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.CustomerDetailsResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.CustomerResponse;
import com.atharva.electricityservicemanagement.tenant.entity.Customer;
import com.atharva.electricityservicemanagement.tenant.entity.CustomerAddress;
import com.atharva.electricityservicemanagement.tenant.entity.CustomerMeter;
import com.atharva.electricityservicemanagement.tenant.entity.CustomerMeterConnection;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CustomerMapper {

    public CustomerResponse customerResponse(Customer customer){
        return CustomerResponse.builder()
                .customerId(customer.getId())
                .customerName(customer.getName())
                .customerEmail(customer.getUsername())
                .mobileNo(customer.getMobileNo())
                .active(isActive(customer))
                .build();
    }

    public CustomerDetailsResponse customerDetailsResponse(Customer customer,List<CustomerAddressResponse> addresses,List<CustomerConnectionResponse> connections){
        return CustomerDetailsResponse.builder()
                .customerId(customer.getId())
                .customerName(customer.getName())
                .customerEmail(customer.getUsername())
                .mobileNo(customer.getMobileNo())
                .active(isActive(customer))
                .addresses(addresses)
                .connections(connections)
                .build();
    }

    public CustomerAddressResponse addressResponse(CustomerAddress address){
        return CustomerAddressResponse.builder()
                .addressId(address.getId())
                .state(address.getTenantState().getName())
                .district(address.getTenantDistrict().getName())
                .city(address.getTenantCity().getName())
                .area(address.getTenantArea().getName())
                .pincode(address.getTenantArea().getPincode())
                .addressLine(address.getAddressLine())
                .landMark(address.getLandMark())
                .build();
    }

    //meter is null until it is installed
    public CustomerConnectionResponse connectionResponse(CustomerMeterConnection connection,CustomerMeter meter){
        return CustomerConnectionResponse.builder()
                .connectionId(connection.getId())
                .addressId(connection.getCustomerAddress().getId())
                .meterTypeId(connection.getMeterType().getId())
                .meterType(connection.getMeterType().getName())
                .connectionStatus(connection.getConnectionStatus())
                .customerMeterId(meter==null ? null : meter.getId())
                .meterNo(meter==null ? null : meter.getMeterNo())
                .build();
    }

    //old rows can have no value, the column default is true
    private boolean isActive(Customer customer){
        return !Boolean.FALSE.equals(customer.getIsActive());
    }
}
