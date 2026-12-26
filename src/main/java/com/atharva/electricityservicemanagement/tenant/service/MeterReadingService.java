package com.atharva.electricityservicemanagement.tenant.service;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.tenant.constants.TenantConstants;
import com.atharva.electricityservicemanagement.tenant.dto.request.MeterReadingRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.MeterReadingResponseForBiller;
import com.atharva.electricityservicemanagement.tenant.entity.CustomerMeter;
import com.atharva.electricityservicemanagement.tenant.entity.MeterReading;
import com.atharva.electricityservicemanagement.tenant.entity.TenantArea;
import com.atharva.electricityservicemanagement.tenant.mappers.MeterReadingMapper;
import com.atharva.electricityservicemanagement.tenant.repository.CustomerMeterRepository;
import com.atharva.electricityservicemanagement.tenant.repository.MeterReadingRepository;
import com.atharva.electricityservicemanagement.tenant.repository.TenantAreaRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.NOT_FOUND;
import static com.atharva.electricityservicemanagement.tenant.constants.TenantConstants.*;

@Service
@RequiredArgsConstructor
public class MeterReadingService {
    private final MeterReadingRepository meterReadingRepository;
    private final CustomerMeterRepository customerMeterRepository;
    private final TenantAreaRepository tenantAreaRepository;
    private final MeterReadingMapper meterReadingMapper;

    @Transactional
    public SingleResponse generateMeterReadings(MeterReadingRequest meterReadingRequest, Long billerId) {
        CustomerMeter customerMeter=customerMeterRepository.findByMeterNo(meterReadingRequest.getMeterNo())
                .orElseThrow(()->new NotFoundException(CUSTOMER_METER+NOT_FOUND));

        MeterReading lastReading=meterReadingRepository.findTopByCustomerMeterOrderByReadingDateDesc(customerMeter)
                .orElse(null);
        if(Objects.isNull(lastReading)){
            MeterReading newMeterReading=MeterReading.builder()
                    .customerMeter(customerMeter)
                    .capturedBy(billerId)
                    .currentReading(meterReadingRequest.getCurrentReading())
                    .previousReading(0L)
                    .readingDate(LocalDateTime.now())
                    .build();
            meterReadingRepository.save(newMeterReading);
        }else{
            MeterReading newMeterReading=MeterReading.builder()
                    .customerMeter(customerMeter)
                    .capturedBy(billerId)
                    .currentReading(meterReadingRequest.getCurrentReading())
                    .previousReading(lastReading.getCurrentReading())
                    .readingDate(LocalDateTime.now())
                    .build();
            meterReadingRepository.save(newMeterReading);
        }

        return SingleResponse.builder()
                .message(METER_READING_GENERATED)
                .build();

    }

    public PageResponse<MeterReadingResponseForBiller> getMeterReadings(String areaName, PlatformUsers biller, Long billerId, int page,int size,String name,String sortDirection) {

        Sort sort =  sortDirection.equalsIgnoreCase("asc")
                ?Sort.by(name).ascending()
                : Sort.by(name).descending();

        Pageable pageable= PageRequest.of(page,5,sort);
        TenantArea tenantArea=tenantAreaRepository.findByName(areaName)
                .orElseThrow(()->new NotFoundException(TENANT_AREA+ TenantConstants.NOT_FOUND));
        Page<MeterReading> meterReadings=meterReadingRepository.findByCapturedBy(billerId,pageable);
        List<MeterReadingResponseForBiller>meterReadingResponseForBillers= meterReadings.getContent().stream().map(meterReadingMapper::meterReadingResponseForBiller).toList();
        return new PageResponse<>(meterReadingResponseForBillers,page,size,meterReadings.getTotalElements(),meterReadings.getTotalPages(),meterReadings.isLast());
    }
}
