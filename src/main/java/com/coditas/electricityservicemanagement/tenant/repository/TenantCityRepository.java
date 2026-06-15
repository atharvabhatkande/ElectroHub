package com.coditas.electricityservicemanagement.tenant.repository;

import com.coditas.electricityservicemanagement.tenant.entity.TenantCity;
import com.coditas.electricityservicemanagement.tenant.entity.TenantDistrict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TenantCityRepository extends JpaRepository<TenantCity,Long> {
    Optional<TenantCity> findByName(String cityName);

    Page<TenantCity> findByDistrict_Id(Long districtId, Pageable pageable);

    Page<TenantCity> findByDistrictIn(List<TenantDistrict> content, Pageable pageable);
}
