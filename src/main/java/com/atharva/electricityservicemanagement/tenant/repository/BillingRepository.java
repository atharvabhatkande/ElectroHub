package com.atharva.electricityservicemanagement.tenant.repository;

import com.atharva.electricityservicemanagement.tenant.entity.Bill;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface BillingRepository extends JpaRepository<Bill,Long> {
    Optional<Bill> findByMeterReading_Id(Long id);

    Page<Bill> findByCustomerMeter_Customer_Username(String username, Pageable pageable);
}
