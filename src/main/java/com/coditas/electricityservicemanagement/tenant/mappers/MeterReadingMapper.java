package com.coditas.electricityservicemanagement.tenant.mappers;

import com.coditas.electricityservicemanagement.tenant.dto.response.MeterReadingResponseForBiller;
import com.coditas.electricityservicemanagement.tenant.entity.MeterReading;
import org.springframework.stereotype.Component;

@Component
public class MeterReadingMapper {

    public MeterReadingResponseForBiller meterReadingResponseForBiller(MeterReading meterReading){

        return MeterReadingResponseForBiller.builder()
                .meterReadingId(meterReading.getId())
                .customerName(meterReading.getCustomerMeter().getCustomer().getName())
                .customerEmail(meterReading.getCustomerMeter().getCustomer().getUsername())
                .previousReading(meterReading.getPreviousReading())
                .currentReading(meterReading.getCurrentReading())
                .build();
    }
}
