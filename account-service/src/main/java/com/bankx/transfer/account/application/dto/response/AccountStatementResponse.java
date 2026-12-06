package com.bankx.transfer.account.application.dto.response;

import com.bankx.transfer.account.domain.enums.AccountStatus;
import com.bankx.transfer.account.domain.enums.AccountType;
import com.bankx.transfer.account.domain.enums.MovementType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record AccountStatementResponse(
        String clientId,
        String clientName,
        LocalDate startDate,
        LocalDate endDate,
        String timeZone,
        LocalDateTime generatedAt,
        List<AccountSummary> accounts) {

    public record AccountSummary(
            String accountNumber,
            AccountType accountType,
            AccountStatus status,
            BigDecimal initialBalance,
            BigDecimal availableBalance,
            BigDecimal totalCredits,
            BigDecimal totalDebits,
            List<MovementLine> movements) {
    }

    public record MovementLine(
            Long id,
            LocalDateTime date,
            MovementType movementType,
            BigDecimal amount,
            BigDecimal balanceAfter,
            String counterpartyAccountNumber,
            String externalBankCode,
            String externalAccountNumber,
            String description) {
    }
}
