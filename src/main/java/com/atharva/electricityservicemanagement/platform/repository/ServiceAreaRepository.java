package com.atharva.electricityservicemanagement.platform.repository;

import com.atharva.electricityservicemanagement.platform.entity.Area;
import com.atharva.electricityservicemanagement.platform.entity.ServiceArea;
import com.atharva.electricityservicemanagement.platform.enums.ServiceType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ServiceAreaRepository extends JpaRepository<ServiceArea,Long> {
    Optional<ServiceArea> findByArea_Id(Long areaId);

    Page<ServiceArea> findByAreaIn(List<Area> content, Pageable pageable);

    Page<ServiceArea> findByArea_City_District_State_Id(Long stateId, Pageable pageable);

    Page<ServiceArea> findByArea_City_District_Id(Long districtId, Pageable pageable);

    Page<ServiceArea> findByArea_City_Id(Long cityId, Pageable pageable);

    Optional<ServiceArea> findByArea_IdAndEmployee_Id(Long areaId, Long id);

    Page<ServiceArea> findByArea_IdAndServiceType(Long areaId, ServiceType serviceType,Pageable pageable);


   Optional<ServiceArea> findByArea_NameAndEmployee_Id(String areaName, Long id);
}
