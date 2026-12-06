package com.bankx.transfer.account.web.exception;

import com.bankx.transfer.account.domain.exception.BusinessException;
import com.bankx.transfer.account.domain.exception.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.core.JacksonException;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusiness(BusinessException exception, HttpServletRequest request) {
        return build(exception.getErrorCode(), request, List.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleInvalidBody(MethodArgumentNotValidException exception,
                                                           HttpServletRequest request) {
        List<ErrorResponse.FieldViolation> violations = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> new ErrorResponse.FieldViolation(error.getField(), error.getDefaultMessage()))
                .toList();

        return build(ErrorCode.INVALID_REQUEST, request, violations);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponse> handleInvalidParameters(HandlerMethodValidationException exception,
                                                                 HttpServletRequest request) {
        List<ErrorResponse.FieldViolation> violations = exception.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> new ErrorResponse.FieldViolation(result.getMethodParameter().getParameterName(), error.getDefaultMessage())))
                .toList();

        return build(ErrorCode.INVALID_REQUEST, request, violations);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException exception,
                                                                   HttpServletRequest request) {
        List<ErrorResponse.FieldViolation> violations = exception.getConstraintViolations().stream()
                .map(violation -> new ErrorResponse.FieldViolation(violation.getPropertyPath().toString(), violation.getMessage()))
                .toList();

        return build(ErrorCode.INVALID_REQUEST, request, violations);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException exception,
                                                            HttpServletRequest request) {
        List<ErrorResponse.FieldViolation> violations = List.of(new ErrorResponse.FieldViolation(exception.getName(), "Invalid value"));

        return build(ErrorCode.INVALID_REQUEST, request, violations);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException exception,
                                                          HttpServletRequest request) {
        if (exception.getCause() instanceof JacksonException jacksonException && !jacksonException.getPath().isEmpty()) {
            String field = jacksonException.getPath().stream()
                    .map(JacksonException.Reference::getPropertyName)
                    .filter(Objects::nonNull)
                    .collect(Collectors.joining("."));
            List<ErrorResponse.FieldViolation> violations = List.of(new ErrorResponse.FieldViolation(field, "Invalid value"));

            return build(ErrorCode.INVALID_REQUEST, request, violations);
        }

        return build(ErrorCode.MALFORMED_REQUEST, request, List.of());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResource(NoResourceFoundException exception,
                                                          HttpServletRequest request) {
        log.debug("No resource found error processing {} {}", request.getMethod(), request.getRequestURI(), exception);
        return build(ErrorCode.RESOURCE_NOT_FOUND, request, List.of());
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException exception,
                                                                  HttpServletRequest request) {
        log.debug("Request method not supported error processing {} {}", request.getMethod(), request.getRequestURI(), exception);
        return build(ErrorCode.METHOD_NOT_ALLOWED, request, List.of());
    }

    @ExceptionHandler(PropertyReferenceException.class)
    public ResponseEntity<ErrorResponse> handleInvalidSort(PropertyReferenceException exception,
                                                           HttpServletRequest request) {
        List<ErrorResponse.FieldViolation> violations = List.of(new ErrorResponse.FieldViolation("sort", "Unknown property " + exception.getPropertyName()));

        return build(ErrorCode.INVALID_REQUEST, request, violations);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrity(DataIntegrityViolationException exception,
                                                             HttpServletRequest request) {
        log.warn("Data integrity violation processing {} {}", request.getMethod(), request.getRequestURI(), exception);
        return build(ErrorCode.DATA_CONFLICT, request, List.of());
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponse> handleOptimisticLock(ObjectOptimisticLockingFailureException exception,
                                                              HttpServletRequest request) {
        log.debug("Object optimistic locking failure error processing {} {}", request.getMethod(), request.getRequestURI(), exception);
        return build(ErrorCode.CONCURRENT_MODIFICATION, request, List.of());
    }

    @ExceptionHandler(PessimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponse> handlePessimisticLock(PessimisticLockingFailureException exception,
                                                               HttpServletRequest request) {
        log.warn("Lock could not be acquired processing {} {}", request.getMethod(), request.getRequestURI(), exception);
        return build(ErrorCode.CONCURRENT_MODIFICATION, request, List.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception exception, HttpServletRequest request) {
        log.error("Unexpected error processing {} {}", request.getMethod(), request.getRequestURI(), exception);
        return build(ErrorCode.INTERNAL_ERROR, request, List.of());
    }

    private ResponseEntity<ErrorResponse> build(ErrorCode errorCode, HttpServletRequest request,
                                                List<ErrorResponse.FieldViolation> violations) {
        ErrorResponse body = new ErrorResponse(
                errorCode.getCode(),
                errorCode.getMessage(),
                errorCode.getHttpStatus().value(),
                request.getRequestURI(),
                OffsetDateTime.now(ZoneOffset.UTC),
                violations);

        return ResponseEntity.status(errorCode.getHttpStatus()).body(body);
    }
}
