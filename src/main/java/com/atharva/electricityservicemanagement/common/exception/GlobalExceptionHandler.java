package com.atharva.electricityservicemanagement.common.exception;

import com.atharva.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.ErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mail.MailException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.DUPLICATE_RECORD;
import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.INVALID_REQUEST;
import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.INVALID_SORT_FIELD;
import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.INVALID_UPLOAD;
import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.MAIL_FAILED;
import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.PARAMETER_MISSING;
import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.UNEXPECTED_ERROR;

@ControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    //error code of PostgreSQL for a duplicate value
    private static final String UNIQUE_VIOLATION="23505";

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ApplicationResponse<List<ErrorResponse>>> handleNotFoundException(NotFoundException e){
        return createResponse(HttpStatus.NOT_FOUND,e.getMessage());
    }

    @ExceptionHandler({AlreadyExistException.class, ConflictException.class})
    public ResponseEntity<ApplicationResponse<List<ErrorResponse>>> handleConflict(RuntimeException e){
        return createResponse(HttpStatus.CONFLICT,e.getMessage());
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApplicationResponse<List<ErrorResponse>>> handleAuthenticationException(AuthenticationException e){
        return createResponse(HttpStatus.UNAUTHORIZED,e.getMessage());
    }

    @ExceptionHandler({ForbiddenException.class, AuthorizationException.class})
    public ResponseEntity<ApplicationResponse<List<ErrorResponse>>> handleForbiddenException(RuntimeException e){
        return createResponse(HttpStatus.FORBIDDEN,e.getMessage());
    }

    @ExceptionHandler(PropertyReferenceException.class)
    public ResponseEntity<ApplicationResponse<List<ErrorResponse>>> handleInvalidSortField(PropertyReferenceException e){
        return createResponse(HttpStatus.BAD_REQUEST,INVALID_SORT_FIELD);
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ApplicationResponse<List<ErrorResponse>>> handleBadRequestException(BadRequestException e){
        return createResponse(HttpStatus.BAD_REQUEST,e.getMessage());
    }

    //the services check for duplicates first, this catches two equal requests at the same moment
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApplicationResponse<List<ErrorResponse>>> handleDataIntegrityViolation(DataIntegrityViolationException e){
        boolean isDuplicate=e.getMostSpecificCause() instanceof SQLException sqlException
                && UNIQUE_VIOLATION.equals(sqlException.getSQLState());
        if(!isDuplicate){
            return handleUnexpectedException(e);
        }
        return createResponse(HttpStatus.CONFLICT,DUPLICATE_RECORD);
    }

    @ExceptionHandler(TooManyRequestsException.class)
    public ResponseEntity<ApplicationResponse<List<ErrorResponse>>> handleTooManyRequests(TooManyRequestsException e){
        return createResponse(HttpStatus.TOO_MANY_REQUESTS,e.getMessage());
    }

    //the message of the exception can contain email addresses, so only its type is logged
    @ExceptionHandler(MailException.class)
    public ResponseEntity<ApplicationResponse<List<ErrorResponse>>> handleMailException(MailException e){
        logger.error("Email could not be sent: {}",e.getClass().getSimpleName());
        return createResponse(HttpStatus.SERVICE_UNAVAILABLE,MAIL_FAILED);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApplicationResponse<List<ErrorResponse>>> handleMissingParameter(MissingServletRequestParameterException e){
        return createMissingResponse(e.getParameterName());
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ApplicationResponse<List<ErrorResponse>>> handleMissingPart(MissingServletRequestPartException e){
        return createMissingResponse(e.getRequestPartName());
    }

    //an upload that is not multipart or is too large
    @ExceptionHandler(MultipartException.class)
    public ResponseEntity<ApplicationResponse<List<ErrorResponse>>> handleInvalidUpload(MultipartException e){
        return createResponse(HttpStatus.BAD_REQUEST,INVALID_UPLOAD);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApplicationResponse<List<ErrorResponse>>> handleUnreadableRequest(Exception e){
        return createResponse(HttpStatus.BAD_REQUEST,INVALID_REQUEST);
    }

    //the details go to the log, because they can contain SQL and must not reach the client
    @ExceptionHandler({SQLException.class,RuntimeException.class})
    public ResponseEntity<ApplicationResponse<List<ErrorResponse>>> handleUnexpectedException(Exception e){
        logger.error("Unexpected error",e);
        return createResponse(HttpStatus.INTERNAL_SERVER_ERROR,UNEXPECTED_ERROR);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApplicationResponse<List<ErrorResponse>>> handleValidationException(MethodArgumentNotValidException e){
        List<ErrorResponse> errorResponses=e.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error->new ErrorResponse(error.getDefaultMessage(), LocalDateTime.now(), HttpStatus.BAD_REQUEST.value(), error.getField()))
                .toList();
        return new ResponseEntity<>(new ApplicationResponse<>(errorResponses),HttpStatus.BAD_REQUEST);
    }

    private ResponseEntity<ApplicationResponse<List<ErrorResponse>>> createResponse(HttpStatus status,String message){
        ErrorResponse errorResponse=new ErrorResponse(message,LocalDateTime.now(),status.value());
        return new ResponseEntity<>(new ApplicationResponse<>(List.of(errorResponse)),status);
    }

    private ResponseEntity<ApplicationResponse<List<ErrorResponse>>> createMissingResponse(String name){
        ErrorResponse errorResponse=new ErrorResponse(PARAMETER_MISSING,LocalDateTime.now(),HttpStatus.BAD_REQUEST.value(),name);
        return new ResponseEntity<>(new ApplicationResponse<>(List.of(errorResponse)),HttpStatus.BAD_REQUEST);
    }
}
