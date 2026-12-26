package com.atharva.electricityservicemanagement.tenant.repository;

import com.atharva.electricityservicemanagement.tenant.entity.MeterReading;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface MeterReadingRepository extends JpaRepository<MeterReading,Long> {

    //a meter only counts upwards, so its highest reading is the last valid one
    Optional<MeterReading> findTopByCustomerMeter_IdAndCurrentReadingIsNotNullOrderByCurrentReadingDesc(Long customerMeterId);

    Optional<MeterReading> findTopByCustomerMeter_IdAndIdLessThanAndCurrentReadingIsNotNullOrderByCurrentReadingDesc(Long customerMeterId, Long id);

    boolean existsByCustomerMeter_IdAndReadingDateGreaterThanEqual(Long customerMeterId, LocalDateTime from);

    boolean existsByCustomerMeter_IdAndIdGreaterThan(Long customerMeterId, Long readingId);

    Page<MeterReading> findByCustomerMeter_MeterNo(String meterNo, Pageable pageable);

    @Query("""
            select r from MeterReading r
            where r.capturedBy = :billerId
            and r.customerMeter.customerMeterConnection.customerAddress.tenantArea.id in :areaIds
            """)
    Page<MeterReading> findReadingsOfBiller(@Param("billerId") Long billerId, @Param("areaIds") List<Long> areaIds, Pageable pageable);
}
