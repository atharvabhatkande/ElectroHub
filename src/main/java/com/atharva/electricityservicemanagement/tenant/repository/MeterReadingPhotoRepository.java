package com.atharva.electricityservicemanagement.tenant.repository;

import com.atharva.electricityservicemanagement.tenant.entity.MeterReadingPhoto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MeterReadingPhotoRepository extends JpaRepository<MeterReadingPhoto,Long> {
    List<MeterReadingPhoto> findByMeterReading_IdOrderById(Long meterReadingId);

    Optional<MeterReadingPhoto> findTopByMeterReading_IdOrderByCapturedAtDesc(Long meterReadingId);

    int countByMeterReading_Id(Long meterReadingId);
}
