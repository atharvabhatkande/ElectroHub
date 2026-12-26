package com.atharva.electricityservicemanagement.tenant.service;

import com.atharva.electricityservicemanagement.common.config.TenantContext;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.ConflictException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.common.util.PhotoStorage;
import com.atharva.electricityservicemanagement.tenant.dto.response.MeterReadingPhotoResponse;
import com.atharva.electricityservicemanagement.tenant.entity.MeterReading;
import com.atharva.electricityservicemanagement.tenant.entity.MeterReadingPhoto;
import com.atharva.electricityservicemanagement.tenant.mappers.MeterReadingMapper;
import com.atharva.electricityservicemanagement.tenant.repository.BillingRepository;
import com.atharva.electricityservicemanagement.tenant.repository.CustomerMeterRepository;
import com.atharva.electricityservicemanagement.tenant.repository.MeterReadingPhotoRepository;
import com.atharva.electricityservicemanagement.tenant.repository.MeterReadingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

import static com.atharva.electricityservicemanagement.tenant.constants.TenantConstants.*;

@Service
@RequiredArgsConstructor
public class MeterReadingPhotoService {
    private final MeterReadingPhotoRepository meterReadingPhotoRepository;
    private final MeterReadingRepository meterReadingRepository;
    private final CustomerMeterRepository customerMeterRepository;
    private final BillingRepository billingRepository;
    private final MeterReadingMapper meterReadingMapper;
    private final PhotoStorage photoStorage;

    //the file is written last. If that fails, the exception also undoes the database record
    @Transactional
    public SingleResponse addPhoto(Long readingId, MultipartFile photo) {
        MeterReading meterReading=meterReadingRepository.findById(readingId)
                .orElseThrow(()->new NotFoundException(METER_READING_NOT_FOUND));
        customerMeterRepository.findForUpdate(meterReading.getCustomerMeter().getMeterNo());
        if(billingRepository.existsByMeterReading_Id(readingId)){
            throw new ConflictException(METER_READING_BILLED);
        }
        LocalDateTime now=LocalDateTime.now();
        checkInterval(meterReading,now);

        String fileName=photoStorage.createFileName(TenantContext.getCurrentSchema(),photo);
        MeterReadingPhoto newPhoto=MeterReadingPhoto.builder()
                .meterReading(meterReading)
                .photoUrl(fileName)
                .capturedAt(now)
                .build();
        meterReadingPhotoRepository.saveAndFlush(newPhoto);
        photoStorage.save(fileName,photo);

        return SingleResponse.builder()
                .message(PHOTO_ADDED)
                .id(newPhoto.getId())
                .build();
    }

    //the server measures the time between two uploads, because a time sent by the client could be forged
    private void checkInterval(MeterReading meterReading,LocalDateTime now){
        int interval=meterReading.getCustomerMeter().getCustomerMeterConnection().getMeterType().getPhotosInterval();
        boolean isTooEarly=meterReadingPhotoRepository.findTopByMeterReading_IdOrderByCapturedAtDesc(meterReading.getId())
                .map(lastPhoto->now.isBefore(lastPhoto.getCapturedAt().plusSeconds(interval)))
                .orElse(false);
        if(isTooEarly){
            throw new ConflictException(PHOTO_TOO_EARLY+interval);
        }
    }

    public List<MeterReadingPhotoResponse> getPhotos(Long readingId) {
        return meterReadingPhotoRepository.findByMeterReading_IdOrderById(readingId).stream()
                .map(meterReadingMapper::photoResponse)
                .toList();
    }

    public Resource getPhotoFile(Long photoId) {
        return photoStorage.load(findPhoto(photoId).getPhotoUrl());
    }

    public String getMeterNo(Long photoId) {
        return findPhoto(photoId).getMeterReading().getCustomerMeter().getMeterNo();
    }

    private MeterReadingPhoto findPhoto(Long photoId){
        return meterReadingPhotoRepository.findById(photoId)
                .orElseThrow(()->new NotFoundException(PHOTO+NOT_FOUND));
    }
}
