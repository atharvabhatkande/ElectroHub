package com.atharva.electricityservicemanagement.tenant.mappers;

import com.atharva.electricityservicemanagement.tenant.dto.response.MeterReadingResponseForBiller;
import com.atharva.electricityservicemanagement.tenant.entity.MeterReading;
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
