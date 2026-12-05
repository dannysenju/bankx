package com.bankx.transfer.account.application.dto.response;

import com.bankx.transfer.account.domain.enums.AccountStatus;
import com.bankx.transfer.account.domain.enums.AccountType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AccountResponse(
        String accountNumber,
        AccountType accountType,
        BigDecimal initialBalance,
        BigDecimal availableBalance,
        AccountStatus status,
        String clientId,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
