package com.atharva.electricityservicemanagement.tenant.repository;

import com.atharva.electricityservicemanagement.tenant.entity.TenantArea;
import com.atharva.electricityservicemanagement.tenant.entity.TenantCity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TenantAreaRepository extends JpaRepository<TenantArea,Long> {
    Optional<TenantArea> findByName(String areaName);

    Page<TenantArea> findByCity_Id(Long cityId, Pageable pageable);

    Page<TenantArea> findByCityIn(List<TenantCity> tenantCities, Pageable pageable);
}
