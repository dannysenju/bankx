package com.bankx.transfer.customer.domain.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    INVALID_REQUEST("CUS-0001", "The request contains invalid fields", HttpStatus.BAD_REQUEST),
    MALFORMED_REQUEST("CUS-0002", "The request body is malformed or unreadable", HttpStatus.BAD_REQUEST),
    RESOURCE_NOT_FOUND("CUS-0003", "The requested resource was not found", HttpStatus.NOT_FOUND),
    METHOD_NOT_ALLOWED("CUS-0004", "The HTTP method is not supported for this resource", HttpStatus.METHOD_NOT_ALLOWED),
    INTERNAL_ERROR("CUS-9999", "An unexpected error occurred", HttpStatus.INTERNAL_SERVER_ERROR);

    private final String code;
    private final String message;
    private final HttpStatus httpStatus;
}
