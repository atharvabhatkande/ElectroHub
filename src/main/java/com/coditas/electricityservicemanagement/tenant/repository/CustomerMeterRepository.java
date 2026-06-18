package com.coditas.electricityservicemanagement.tenant.repository;

import com.coditas.electricityservicemanagement.tenant.entity.CustomerAddress;
import com.coditas.electricityservicemanagement.tenant.entity.CustomerMeter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CustomerMeterRepository extends JpaRepository<CustomerMeter,Long> {
    Optional<CustomerMeter> findByCustomerMeterConnection_Id(Long customerMeterConnectionId);

    List<CustomerMeter> findByCustomerMeterConnection_CustomerAddress_TenantArea_Name(String areaName);

    Optional<CustomerMeter> findByMeterNo(String customerMeterNo);
}
