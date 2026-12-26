package com.atharva.electricityservicemanagement.tenant.repository;

import com.atharva.electricityservicemanagement.tenant.entity.CustomerAddress;
import com.atharva.electricityservicemanagement.tenant.entity.CustomerMeter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CustomerMeterRepository extends JpaRepository<CustomerMeter,Long> {
    Optional<CustomerMeter> findByCustomerMeterConnection_Id(Long customerMeterConnectionId);

    Page<CustomerMeter> findByCustomerMeterConnection_CustomerAddress_TenantArea_Name(String areaName,Pageable pageable);

    Optional<CustomerMeter> findByMeterNo(String customerMeterNo);

    Page<CustomerMeter> findByCustomer_Id(Long id, Pageable pageable);
}
