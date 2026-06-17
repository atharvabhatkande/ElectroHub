package com.coditas.electricityservicemanagement.platform.repository;

import com.coditas.electricityservicemanagement.platform.entity.CustomerMeterConnectionRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CustomerMeterConnectionRequestRepository extends JpaRepository<CustomerMeterConnectionRequest,Long> {
}
