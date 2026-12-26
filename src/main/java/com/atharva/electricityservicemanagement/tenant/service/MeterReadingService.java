package com.atharva.electricityservicemanagement.tenant.service;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AlreadyExistException;
import com.atharva.electricityservicemanagement.common.exception.BadRequestException;
import com.atharva.electricityservicemanagement.common.exception.ConflictException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.common.util.PageRequests;
import com.atharva.electricityservicemanagement.tenant.dto.request.MeterReadingRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.MeterReadingResponseForBiller;
import com.atharva.electricityservicemanagement.tenant.entity.CustomerMeter;
import com.atharva.electricityservicemanagement.tenant.entity.MeterReading;
import com.atharva.electricityservicemanagement.tenant.enums.CustomerMeterStatus;
import com.atharva.electricityservicemanagement.tenant.mappers.MeterReadingMapper;
import com.atharva.electricityservicemanagement.tenant.repository.BillingRepository;
import com.atharva.electricityservicemanagement.tenant.repository.CustomerMeterRepository;
import com.atharva.electricityservicemanagement.tenant.repository.MeterReadingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static com.atharva.electricityservicemanagement.tenant.constants.TenantConstants.*;

@Service
@RequiredArgsConstructor
public class MeterReadingService {
    private static final List<String> SORT_FIELDS=List.of("id","readingDate","currentReading");

    private final MeterReadingRepository meterReadingRepository;
    private final CustomerMeterRepository customerMeterRepository;
    private final BillingRepository billingRepository;
    private final MeterReadingMapper meterReadingMapper;

    //a meter has one reading per calendar month. The date is always today, the client cannot choose it
    @Transactional
    public SingleResponse generateMeterReadings(MeterReadingRequest meterReadingRequest, Long billerId) {
        if((meterReadingRequest.getLatitude()==null)!=(meterReadingRequest.getLongitude()==null)){
            throw new BadRequestException(LOCATION_INCOMPLETE);
        }
        CustomerMeter customerMeter=lockMeter(meterReadingRequest.getMeterNo());
        if(customerMeter.getCustomerMeterStatus()!=CustomerMeterStatus.ACTIVE){
            throw new ConflictException(METER_NOT_ACTIVE);
        }
        LocalDateTime now=LocalDateTime.now();
        LocalDate billingMonth=now.toLocalDate().withDayOfMonth(1);
        if(meterReadingRepository.existsByCustomerMeter_IdAndReadingDateGreaterThanEqual(customerMeter.getId(),billingMonth.atStartOfDay())){
            throw new AlreadyExistException(METER_READING_EXISTS);
        }
        Long previousReading=getPreviousReading(customerMeter);
        checkNotLower(meterReadingRequest.getCurrentReading(),previousReading);

        MeterReading newMeterReading=MeterReading.builder()
                .customerMeter(customerMeter)
                .capturedBy(billerId)
                .previousReading(previousReading)
                .currentReading(meterReadingRequest.getCurrentReading())
                .readingDate(now)
                .billingMonth(billingMonth)
                .latitude(meterReadingRequest.getLatitude())
                .longitude(meterReadingRequest.getLongitude())
                .build();
        meterReadingRepository.save(newMeterReading);

        return SingleResponse.builder()
                .message(METER_READING_GENERATED)
                .id(newMeterReading.getId())
                .build();
    }

    //corrects a typing mistake. Not possible after the bill, or after the next reading was based on this one
    @Transactional
    public SingleResponse updateMeterReading(Long readingId, Long currentReading, Long billerId) {
        MeterReading meterReading=findReading(readingId);
        lockMeter(meterReading.getCustomerMeter().getMeterNo());
        if(billingRepository.existsByMeterReading_Id(readingId)){
            throw new ConflictException(METER_READING_BILLED);
        }
        if(meterReadingRepository.existsByCustomerMeter_IdAndIdGreaterThan(meterReading.getCustomerMeter().getId(),readingId)){
            throw new ConflictException(METER_READING_NOT_LATEST);
        }
        if(meterReading.getPreviousReading()==null){
            throw new ConflictException(METER_READING_INVALID);
        }
        checkNotLower(currentReading,meterReading.getPreviousReading());
        meterReading.setCurrentReading(currentReading);
        meterReading.setCapturedBy(billerId);

        return SingleResponse.builder()
                .message(METER_READING_UPDATED)
                .build();
    }

    //the last valid reading, or the number on the meter when it was installed
    private Long getPreviousReading(CustomerMeter customerMeter){
        Long previousReading=meterReadingRepository.findTopByCustomerMeter_IdAndCurrentReadingIsNotNullOrderByCurrentReadingDesc(customerMeter.getId())
                .map(MeterReading::getCurrentReading)
                .orElse(customerMeter.getInitialReading());
        if(previousReading==null){
            throw new ConflictException(INITIAL_READING_MISSING);
        }
        return previousReading;
    }

    private void checkNotLower(Long currentReading,Long previousReading){
        if(currentReading<previousReading){
            throw new BadRequestException(METER_READING_TOO_LOW+previousReading);
        }
    }

    //the readings this biller entered in the given areas
    public PageResponse<MeterReadingResponseForBiller> getMeterReadings(List<Long> tenantAreaIds,Long billerId,int page,int size,String name,String sortDirection) {
        return toPageResponse(meterReadingRepository.findReadingsOfBiller(billerId,tenantAreaIds,PageRequests.of(page,size,name,sortDirection,SORT_FIELDS)));
    }

    //the history of one meter, no matter who entered the readings
    public PageResponse<MeterReadingResponseForBiller> getReadingsOfMeter(String meterNo,int page,int size,String name,String sortDirection) {
        return toPageResponse(meterReadingRepository.findByCustomerMeter_MeterNo(meterNo,PageRequests.of(page,size,name,sortDirection,SORT_FIELDS)));
    }

    public String getMeterNo(Long readingId){
        return findReading(readingId).getCustomerMeter().getMeterNo();
    }

    private PageResponse<MeterReadingResponseForBiller> toPageResponse(Page<MeterReading> meterReadings){
        List<Long> billedIds=billingRepository.findBilledReadingIds(meterReadings.getContent().stream().map(MeterReading::getId).toList());
        List<MeterReadingResponseForBiller> responses=meterReadings.getContent().stream()
                .map(meterReading->meterReadingMapper.meterReadingResponseForBiller(meterReading,billedIds.contains(meterReading.getId())))
                .toList();
        return new PageResponse<>(responses,meterReadings.getNumber(),meterReadings.getSize(),meterReadings.getTotalElements(),meterReadings.getTotalPages(),meterReadings.isLast());
    }

    private MeterReading findReading(Long readingId){
        return meterReadingRepository.findById(readingId)
                .orElseThrow(()->new NotFoundException(METER_READING_NOT_FOUND));
    }

    private CustomerMeter lockMeter(String meterNo){
        return customerMeterRepository.findForUpdate(meterNo)
                .orElseThrow(()->new NotFoundException(CUSTOMER_METER+NOT_FOUND));
    }
}
