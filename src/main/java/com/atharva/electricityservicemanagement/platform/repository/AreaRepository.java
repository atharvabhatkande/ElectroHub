package com.atharva.electricityservicemanagement.platform.repository;

import com.atharva.electricityservicemanagement.platform.entity.Area;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AreaRepository extends JpaRepository<Area,Long> {
    //the same name can exist in several cities
    List<Area> findByName(String areaName);

    boolean existsByNameIgnoreCaseAndCity_Id(String areaName, Long cityId);

    Page<Area> findByCity_CityHead_Id(Long cityHeadId, Pageable pageable);

    Page<Area> findByCity_District_DistrictHead_Id(Long districtHeadId, Pageable pageable);

    Page<Area> findByCity_District_State_StateHead_Id(Long stateHeadId, Pageable pageable);

    Page<Area> findByCity_Id(Long cityId, Pageable pageable);

    Page<Area> findByCity_District_State_Id(Long stateId, Pageable pageable);

    Page<Area> findByCity_District_Id(Long districtId, Pageable pageable);
}
