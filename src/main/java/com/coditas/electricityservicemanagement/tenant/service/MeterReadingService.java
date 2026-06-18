package com.coditas.electricityservicemanagement.tenant.service;

import com.coditas.electricityservicemanagement.common.dto.response.SingleResponse;
import com.coditas.electricityservicemanagement.common.exception.NotFoundException;
import com.coditas.electricityservicemanagement.tenant.entity.CustomerMeter;
import com.coditas.electricityservicemanagement.tenant.entity.MeterReading;
import com.coditas.electricityservicemanagement.tenant.repository.CustomerMeterRepository;
import com.coditas.electricityservicemanagement.tenant.repository.MeterReadingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import static com.coditas.electricityservicemanagement.common.constants.ValidationConstants.NOT_FOUND;
import static com.coditas.electricityservicemanagement.tenant.constants.TenantConstants.CUSTOMER_METER;

@Service
@RequiredArgsConstructor
public class MeterReadingService {
    private final MeterReadingRepository meterReadingRepository;
    private final CustomerMeterRepository customerMeterRepository;

    public SingleResponse generateMeterReadings(String customerMeterNo, Long billerId) {
        CustomerMeter customerMeter=customerMeterRepository.findByMeterNo(customerMeterNo)
                .orElseThrow(()->new NotFoundException(CUSTOMER_METER+NOT_FOUND));

        MeterReading meterReading=meterReadingRepository.findByCustomerMeter
    }
}
