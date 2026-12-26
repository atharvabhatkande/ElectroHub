package com.atharva.electricityservicemanagement.tenant.mappers;

import com.atharva.electricityservicemanagement.tenant.dto.response.MeterReadingPhotoResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.MeterReadingResponseForBiller;
import com.atharva.electricityservicemanagement.tenant.entity.MeterReading;
import com.atharva.electricityservicemanagement.tenant.entity.MeterReadingPhoto;
import org.springframework.stereotype.Component;

import java.time.YearMonth;

@Component
public class MeterReadingMapper {

    public MeterReadingResponseForBiller meterReadingResponseForBiller(MeterReading meterReading,boolean billed){
        return MeterReadingResponseForBiller.builder()
                .meterReadingId(meterReading.getId())
                .meterNo(meterReading.getCustomerMeter().getMeterNo())
                .customerName(meterReading.getCustomerMeter().getCustomer().getName())
                .customerEmail(meterReading.getCustomerMeter().getCustomer().getUsername())
                .previousReading(meterReading.getPreviousReading())
                .currentReading(meterReading.getCurrentReading())
                .billingMonth(billingMonth(meterReading))
                .readingDate(meterReading.getReadingDate())
                .capturedBy(meterReading.getCapturedBy())
                .latitude(meterReading.getLatitude())
                .longitude(meterReading.getLongitude())
                .billed(billed)
                .build();
    }

    //the database stores the first day of the month. Some old readings have no month
    public static YearMonth billingMonth(MeterReading meterReading){
        return meterReading.getBillingMonth()==null ? null : YearMonth.from(meterReading.getBillingMonth());
    }

    public MeterReadingPhotoResponse photoResponse(MeterReadingPhoto photo){
        return MeterReadingPhotoResponse.builder()
                .photoId(photo.getId())
                .capturedAt(photo.getCapturedAt())
                .build();
    }
}
