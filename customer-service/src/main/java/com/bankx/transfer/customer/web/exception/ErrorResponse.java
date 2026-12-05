package com.bankx.transfer.customer.web.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.OffsetDateTime;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ErrorResponse(
        String code,
        String message,
        int status,
        String path,
        OffsetDateTime timestamp,
        List<FieldViolation> violations) {

    public record FieldViolation(String field, String message) {
    }
}
