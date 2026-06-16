package com.coditas.electricityservicemanagement.platform.controller;
import com.coditas.electricityservicemanagement.common.dto.response.SingleResponse;
import com.coditas.electricityservicemanagement.platform.dto.request.TimeSlotRequest;
import com.coditas.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.coditas.electricityservicemanagement.platform.dto.response.TimeSlotResponse;
import com.coditas.electricityservicemanagement.platform.service.TimeSlotsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/paltform/time-slots")
public class TimeSlotController {

    private final TimeSlotsService timeSlotsService;

    @PostMapping
    public ResponseEntity<ApplicationResponse<SingleResponse>>addTimeSlot(@RequestBody TimeSlotRequest timeSlotRequest){
        ApplicationResponse<SingleResponse>applicationResponse=new ApplicationResponse<>(timeSlotsService.addTimeSlot(timeSlotRequest));

        return ResponseEntity.status(HttpStatus.CREATED).body(applicationResponse);
    }

    @GetMapping("/{timeSlotType}")
    public ResponseEntity<ApplicationResponse<List<TimeSlotResponse>>>getTimeSlots(@PathVariable String timeSlotType){
        ApplicationResponse<List<TimeSlotResponse>>applicationResponse=new ApplicationResponse<>(timeSlotsService.getTimeSlots(timeSlotType));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }


}
