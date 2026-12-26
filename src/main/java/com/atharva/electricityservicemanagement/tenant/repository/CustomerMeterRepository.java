package com.atharva.electricityservicemanagement.tenant.repository;

import com.atharva.electricityservicemanagement.tenant.entity.CustomerMeter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

@Repository
public interface CustomerMeterRepository extends JpaRepository<CustomerMeter,Long> {
    Optional<CustomerMeter> findByCustomerMeterConnection_Id(Long customerMeterConnectionId);

    Page<CustomerMeter> findByCustomerMeterConnection_CustomerAddress_TenantArea_IdIn(List<Long> areaIds,Pageable pageable);

    Optional<CustomerMeter> findByMeterNo(String customerMeterNo);

    //locks the meter until the transaction ends. Readings, photos and bills of one meter are therefore saved one after the other
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from CustomerMeter m where m.meterNo = :meterNo")
    Optional<CustomerMeter> findForUpdate(@Param("meterNo") String meterNo);

    Page<CustomerMeter> findByCustomer_Id(Long id, Pageable pageable);
}
