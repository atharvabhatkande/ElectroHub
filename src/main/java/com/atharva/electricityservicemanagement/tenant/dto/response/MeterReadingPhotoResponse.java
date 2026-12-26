package com.atharva.electricityservicemanagement.tenant.dto.response;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MeterReadingPhotoResponse {
    private Long photoId;
    private LocalDateTime capturedAt;
}
