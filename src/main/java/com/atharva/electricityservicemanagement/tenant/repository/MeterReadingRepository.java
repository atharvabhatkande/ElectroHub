package com.atharva.electricityservicemanagement.tenant.repository;

import com.atharva.electricityservicemanagement.tenant.entity.CustomerMeter;
import com.atharva.electricityservicemanagement.tenant.entity.MeterReading;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MeterReadingRepository extends JpaRepository<MeterReading,Long> {
    Optional<MeterReading> findTopByCustomerMeterOrderByReadingDateDesc(CustomerMeter customerMeter);

    Page<MeterReading> findByCapturedBy(Long capturedBy, Pageable pageable);
}
