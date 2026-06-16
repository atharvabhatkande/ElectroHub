package com.coditas.electricityservicemanagement.platform.service;

import com.coditas.electricityservicemanagement.common.dto.response.SingleResponse;
import com.coditas.electricityservicemanagement.common.exception.AlreadyExistException;
import com.coditas.electricityservicemanagement.platform.dto.request.TimeSlotRequest;
import com.coditas.electricityservicemanagement.platform.dto.response.ErrorResponse;
import com.coditas.electricityservicemanagement.platform.dto.response.TimeSlotResponse;
import com.coditas.electricityservicemanagement.platform.entity.TimeSlot;
import com.coditas.electricityservicemanagement.platform.enums.TimeSlotType;
import com.coditas.electricityservicemanagement.platform.mappers.TimeSlotMapper;
import com.coditas.electricityservicemanagement.platform.repository.TimeSlotsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

import static com.coditas.electricityservicemanagement.common.constants.ValidationConstants.*;

@Service
@RequiredArgsConstructor
public class TimeSlotsService {

    private final TimeSlotsRepository timeSlotsRepository;
    private final TimeSlotMapper timeSlotMapper;

    public SingleResponse addTimeSlot(TimeSlotRequest timeSlotRequest) {

        TimeSlot timeSlot=timeSlotsRepository.findByStartTimeAndEndTime(timeSlotRequest.getStartTime(),timeSlotRequest.getEndTime())
                .orElse(null);

        if(!Objects.isNull(timeSlot)){
            throw new AlreadyExistException(TIME_SLOT+ALREADY_EXIST);
        }
        TimeSlot newTimeSlot=TimeSlot.builder()
                .startTime(timeSlotRequest.getStartTime())
                .endTime(timeSlotRequest.getEndTime())
                .name(TimeSlotType.valueOf(timeSlotRequest.getSlotName()))
                .build();

        timeSlotsRepository.save(newTimeSlot);

        return SingleResponse.builder()
                .message(TIME_SLOT_CREATED)
                .build();
    }

    public List<TimeSlotResponse> getTimeSlots(String timeSlotType) {
        List<TimeSlot>timeSlots=timeSlotsRepository.findByName(TimeSlotType.valueOf(timeSlotType));
        return timeSlots.stream().map(timeSlotMapper::timeSlotResponse).toList();

    }
}
