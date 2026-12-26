package com.atharva.electricityservicemanagement.tenant.mappers;

import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterResponseForBill;
import com.atharva.electricityservicemanagement.platform.dto.response.MeterResponseForBill;
import com.atharva.electricityservicemanagement.tenant.dto.response.CustomerAddressResponse;
import com.atharva.electricityservicemanagement.tenant.entity.CustomerMeter;
import org.springframework.stereotype.Component;

@Component
public class CustomerMeterMapper {

    public CustomerMeterResponseForBill customerMeterResponseForBill(CustomerMeter customerMeter){
        return CustomerMeterResponseForBill.builder()
                .customerName(customerMeter.getCustomer().getName())
                .customerEmail(customerMeter.getCustomer().getUsername())
                .meter(MeterResponseForBill.builder()
                        .customerMeterNo(customerMeter.getMeterNo())
                        .meterStatus(customerMeter.getCustomerMeterStatus())
                        .initialReading(customerMeter.getInitialReading())
                        .installationDate(customerMeter.getInstallationDate())
                        .meterType(customerMeter.getCustomerMeterConnection().getMeterType().getName())
                        .ratePerUnit(customerMeter.getCustomerMeterConnection().getMeterType().getRatePerUnit())
                        .fixedCharge(customerMeter.getCustomerMeterConnection().getMeterType().getFixedCharge())
                        .photosRequired(customerMeter.getCustomerMeterConnection().getMeterType().getPhotosRequired())
                        .photosInterval(customerMeter.getCustomerMeterConnection().getMeterType().getPhotosInterval())
                        .build())
                .address(CustomerAddressResponse.builder()
                        .state(customerMeter.getCustomerMeterConnection().getCustomerAddress().getTenantState().getName())
                        .district(customerMeter.getCustomerMeterConnection().getCustomerAddress().getTenantDistrict().getName())
                        .city(customerMeter.getCustomerMeterConnection().getCustomerAddress().getTenantCity().getName())
                        .area(customerMeter.getCustomerMeterConnection().getCustomerAddress().getTenantArea().getName())
                        .pincode(customerMeter.getCustomerMeterConnection().getCustomerAddress().getTenantArea().getPincode())
                        .addressLine(customerMeter.getCustomerMeterConnection().getCustomerAddress().getAddressLine())
                        .build())
                .build();

    }

    public CustomerMeterResponse customerMeterResponse(CustomerMeter customerMeter){

        return CustomerMeterResponse.builder()
                .customerMeterConnectionId(customerMeter.getCustomerMeterConnection().getId())
                .customerMeterId(customerMeter.getId())
                .meterNo(customerMeter.getMeterNo())
                .meterStatus(customerMeter.getCustomerMeterStatus())
                .initialReading(customerMeter.getInitialReading())
                .installationDate(customerMeter.getInstallationDate())
                .meterTypeId(customerMeter.getCustomerMeterConnection().getMeterType().getId())
                .meterType(customerMeter.getCustomerMeterConnection().getMeterType().getName())
                .meterDescription(customerMeter.getCustomerMeterConnection().getMeterType().getDescription())
                .customerArea(customerMeter.getCustomerMeterConnection().getCustomerAddress().getTenantArea().getName())
                .build();
    }


}
