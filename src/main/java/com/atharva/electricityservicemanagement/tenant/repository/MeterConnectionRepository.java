package com.atharva.electricityservicemanagement.tenant.repository;

import com.atharva.electricityservicemanagement.tenant.entity.CustomerMeterConnection;
import com.atharva.electricityservicemanagement.tenant.enums.MeterConnectionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MeterConnectionRepository extends JpaRepository<CustomerMeterConnection,Long> {
    Optional<CustomerMeterConnection> findByCustomer_IdAndCustomerAddress_Id(Long id, Long id1);


    Page<CustomerMeterConnection> findByCustomer_IdAndCustomerAddress_TenantArea_IdInAndConnectionStatus(Long id, List<Long> areaIds, MeterConnectionStatus meterConnectionStatus, Pageable pageable);

    List<CustomerMeterConnection> findByCustomer_IdOrderById(Long customerId);

    Page<CustomerMeterConnection> findByCustomer_Id(Long customerId, Pageable pageable);



    Page<CustomerMeterConnection> findByCustomerAddress_TenantCity_IdInAndConnectionStatus(List<Long> cityIds, MeterConnectionStatus meterConnectionStatus, Pageable pageable);

    Page<CustomerMeterConnection> findByCustomerAddress_TenantArea_IdInAndConnectionStatus(List<Long> areaIds, MeterConnectionStatus meterConnectionStatus, Pageable pageable);
}
