package com.bankx.transfer.account.application.dto.response;

import com.bankx.transfer.account.domain.enums.MovementType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MovementResponse(
        Long id,
        MovementType movementType,
        BigDecimal amount,
        BigDecimal signedAmount,
        String fromAccountNumber,
        String toAccountNumber,
        BigDecimal fromBalanceAfter,
        BigDecimal toBalanceAfter,
        String externalBankCode,
        String externalAccountNumber,
        String description,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
