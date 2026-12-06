package com.bankx.transfer.account.domain.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {
    INVALID_REQUEST("ACC-0001", "The request contains invalid fields", HttpStatus.BAD_REQUEST),
    MALFORMED_REQUEST("ACC-0002", "The request body is malformed or unreadable", HttpStatus.BAD_REQUEST),
    RESOURCE_NOT_FOUND("ACC-0003", "The requested resource was not found", HttpStatus.NOT_FOUND),
    METHOD_NOT_ALLOWED("ACC-0004", "The HTTP method is not supported for this resource", HttpStatus.METHOD_NOT_ALLOWED),
    DATA_CONFLICT("ACC-0005", "The request conflicts with existing data", HttpStatus.CONFLICT),
    CONCURRENT_MODIFICATION("ACC-0006", "The resource was modified by another request, please retry", HttpStatus.CONFLICT),
    ACCOUNT_NOT_FOUND("ACC-1001", "Account not found", HttpStatus.NOT_FOUND),
    CLIENT_NOT_FOUND("ACC-1002", "Client not found", HttpStatus.NOT_FOUND),
    CLIENT_INACTIVE("ACC-1003", "Client is inactive", HttpStatus.UNPROCESSABLE_CONTENT),
    MOVEMENT_NOT_FOUND("ACC-1004", "Movement not found", HttpStatus.NOT_FOUND),
    ACCOUNT_NUMBER_EXHAUSTED("ACC-1005", "No account numbers available for this account type", HttpStatus.CONFLICT),
    INSUFFICIENT_BALANCE("ACC-2001", "Saldo no disponible", HttpStatus.UNPROCESSABLE_CONTENT),
    INVALID_AMOUNT("ACC-2002", "Amount must not be zero and its sign must match the movement type", HttpStatus.BAD_REQUEST),
    COUNTERPARTY_REQUIRED("ACC-2003", "Counterparty account number is required for P2P movements", HttpStatus.BAD_REQUEST),
    EXTERNAL_BANK_DATA_REQUIRED("ACC-2004", "External bank code and account number are required for external transfers", HttpStatus.BAD_REQUEST),
    SAME_ACCOUNT_TRANSFER("ACC-2005", "Source and destination accounts must be different", HttpStatus.BAD_REQUEST),
    ACCOUNT_INACTIVE("ACC-2006", "Account is inactive", HttpStatus.UNPROCESSABLE_CONTENT),
    IDEMPOTENCY_KEY_REUSED("ACC-2007", "Idempotency key was already used with a different request", HttpStatus.CONFLICT),
    FIELD_NOT_ALLOWED("ACC-2008", "The request contains fields that are not allowed for this movement type", HttpStatus.BAD_REQUEST),
    DATE_RANGE_INVERTED("ACC-3001", "Start date must not be after end date", HttpStatus.BAD_REQUEST),
    DATE_RANGE_TOO_LONG("ACC-3002", "Date range exceeds the maximum allowed days", HttpStatus.BAD_REQUEST),
    INTERNAL_ERROR("ACC-9999", "An unexpected error occurred", HttpStatus.INTERNAL_SERVER_ERROR);

    private final String code;
    private final String message;
    private final HttpStatus httpStatus;
}
