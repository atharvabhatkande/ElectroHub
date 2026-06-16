package com.coditas.electricityservicemanagement.tenant.repository;

import com.coditas.electricityservicemanagement.tenant.entity.CustomerMeterConnection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MeterConnectionRepository extends JpaRepository<CustomerMeterConnection,Long> {
    Optional<CustomerMeterConnection> findByCustomer_IdAndCustomerAddress_Id(Long id, Long id1);

    Page<CustomerMeterConnection> findByCustomer_Id(Long customerId, Pageable pageable);
}
