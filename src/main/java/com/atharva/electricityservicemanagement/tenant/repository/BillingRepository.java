package com.atharva.electricityservicemanagement.tenant.repository;

import com.atharva.electricityservicemanagement.platform.enums.BillingStatus;
import com.atharva.electricityservicemanagement.tenant.entity.Bill;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface BillingRepository extends JpaRepository<Bill,Long> {

    //a null parameter means "do not filter by this". The cast tells PostgreSQL the type of an empty date
    String MATCHES_FILTER="""
            (:meterNo is null or b.customerMeter.meterNo = :meterNo)
            and (:status is null or b.billStatus = :status)
            and (cast(:billingMonth as LocalDate) is null or b.meterReading.billingMonth = :billingMonth)
            """;

    boolean existsByMeterReading_Id(Long meterReadingId);

    @Query("select b.meterReading.id from Bill b where b.meterReading.id in :readingIds")
    List<Long> findBilledReadingIds(@Param("readingIds") List<Long> readingIds);

    Optional<Bill> findByIdAndCustomerMeter_Customer_Id(Long billId, Long customerId);

    @Query("select b from Bill b where (:customerId is null or b.customerMeter.customer.id = :customerId) and "+MATCHES_FILTER)
    Page<Bill> findBills(@Param("customerId") Long customerId,
                         @Param("meterNo") String meterNo,
                         @Param("status") BillingStatus status,
                         @Param("billingMonth") LocalDate billingMonth,
                         Pageable pageable);

    @Query("select b from Bill b where b.customerMeter.customerMeterConnection.customerAddress.tenantArea.id in :areaIds and "+MATCHES_FILTER)
    Page<Bill> findBillsOfAreas(@Param("areaIds") List<Long> areaIds,
                                @Param("meterNo") String meterNo,
                                @Param("status") BillingStatus status,
                                @Param("billingMonth") LocalDate billingMonth,
                                Pageable pageable);
}
