package com.atharva.electricityservicemanagement.common.util;

import com.atharva.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.ErrorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;

//GlobalExceptionHandler only sees errors thrown by controllers. Security errors happen earlier, in the filters
@Component
@RequiredArgsConstructor
public class ErrorResponseWriter {
    private final ObjectMapper objectMapper;

    public void write(HttpServletResponse response,HttpStatus status,String message) throws IOException {
        ErrorResponse errorResponse=new ErrorResponse(message,status.value());
        ApplicationResponse<List<ErrorResponse>> applicationResponse=new ApplicationResponse<>(List.of(errorResponse));
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(applicationResponse));
    }
}
