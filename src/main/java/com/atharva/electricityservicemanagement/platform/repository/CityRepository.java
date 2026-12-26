package com.atharva.electricityservicemanagement.platform.repository;

import com.atharva.electricityservicemanagement.platform.entity.City;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CityRepository extends JpaRepository<City,Long> {
    //the same name can exist in several districts
    List<City> findByName(String cityName);

    boolean existsByNameIgnoreCaseAndDistrict_Id(String cityName, Long districtId);

    Page<City> findByDistrict_State_Id(Long stateId, Pageable pageable);

    Page<City> findByCityHead_Id(Long cityHeadId, Pageable pageable);

    Page<City> findByDistrict_DistrictHead_Id(Long districtHeadId, Pageable pageable);

    Page<City> findByDistrict_State_StateHead_Id(Long stateHeadId, Pageable pageable);

    Page<City> findByDistrict_Id(Long districtId,Pageable pageable);
}
