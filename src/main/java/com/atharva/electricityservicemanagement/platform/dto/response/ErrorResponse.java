package com.atharva.electricityservicemanagement.platform.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ErrorResponse {

    private String message;
    private LocalDateTime localDateTime;
    private Integer statusCode;
    //name of the invalid request field, only for validation errors
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String field;

    public ErrorResponse(String message, LocalDateTime localDateTime, Integer statusCode) {
        this.message = message;
        this.localDateTime = localDateTime;
        this.statusCode = statusCode;
    }

    public ErrorResponse(String message, Integer statusCode) {
        this.message = message;
        this.statusCode = statusCode;
    }
}
