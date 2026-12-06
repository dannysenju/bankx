package com.bankx.transfer.account.application.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;

public record AccountStatementRequest(
        @NotBlank @Pattern(regexp = "^\\d{6,20}$", message = "must contain between 6 and 20 digits") String clientId,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate) {
}
