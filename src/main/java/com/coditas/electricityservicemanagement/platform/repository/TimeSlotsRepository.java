package com.coditas.electricityservicemanagement.platform.repository;

import com.coditas.electricityservicemanagement.platform.entity.TimeSlot;
import com.coditas.electricityservicemanagement.platform.enums.TimeSlotType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TimeSlotsRepository extends JpaRepository<TimeSlot,Long> {
    Optional<TimeSlot> findByStartTimeAndEndTime(LocalDateTime startTime,LocalDateTime endTime);
    List<TimeSlot> findByName(TimeSlotType timeSlotType);
}
