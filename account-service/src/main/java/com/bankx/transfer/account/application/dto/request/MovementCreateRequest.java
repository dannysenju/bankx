package com.bankx.transfer.account.application.dto.request;

import com.bankx.transfer.account.domain.enums.MovementType;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record MovementCreateRequest(
        @NotBlank @Pattern(regexp = ACCOUNT_NUMBER, message = ACCOUNT_NUMBER_MESSAGE) String accountNumber,
        @NotNull MovementType movementType,
        @NotNull @Digits(integer = 17, fraction = 2) BigDecimal amount,
        @Pattern(regexp = ACCOUNT_NUMBER, message = ACCOUNT_NUMBER_MESSAGE) String counterpartyAccountNumber,
        @Pattern(regexp = "^[A-Za-z0-9]{2,20}$", message = "must contain between 2 and 20 letters or digits")
        String externalBankCode,
        @Pattern(regexp = "^[A-Za-z0-9]{4,34}$", message = "must contain between 4 and 34 letters or digits")
        String externalAccountNumber,
        @Size(max = 255) String description) {

    public static final String ACCOUNT_NUMBER = "^\\d{10}$";
    public static final String ACCOUNT_NUMBER_MESSAGE = "must contain exactly 10 digits";
}
