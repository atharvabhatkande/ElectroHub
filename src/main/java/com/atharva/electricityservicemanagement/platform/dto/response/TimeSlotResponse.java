package com.atharva.electricityservicemanagement.platform.dto.response;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TimeSlotResponse {
    private LocalDateTime startTime;
    private LocalDateTime endTime;
}
