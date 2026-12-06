package com.bankx.transfer.account.application.mapper;

import com.bankx.transfer.account.application.dto.response.MovementResponse;
import com.bankx.transfer.account.domain.entity.Account;
import com.bankx.transfer.account.domain.entity.Movement;

import java.math.BigDecimal;

public final class MovementMapper {

    private MovementMapper() {
    }

    public static MovementResponse toResponse(Movement movement) {
        return toResponse(movement, null);
    }

    public static MovementResponse toResponse(Movement movement, String perspectiveAccountNumber) {
        return new MovementResponse(
                movement.getId(),
                movement.getMovementType(),
                movement.getAmount(),
                signedAmount(movement, perspectiveAccountNumber),
                accountNumberOf(movement.getFromAccount()),
                accountNumberOf(movement.getToAccount()),
                movement.getFromBalanceAfter(),
                movement.getToBalanceAfter(),
                movement.getExternalBankCode(),
                movement.getExternalAccountNumber(),
                movement.getDescription(),
                movement.getCreatedAt(),
                movement.getUpdatedAt());
    }

    public static BigDecimal signedAmount(Movement movement, String perspectiveAccountNumber) {
        String toNumber = accountNumberOf(movement.getToAccount());
        String fromNumber = accountNumberOf(movement.getFromAccount());
        if (perspectiveAccountNumber != null && perspectiveAccountNumber.equals(toNumber)) {
            return movement.getAmount();
        }
        if (perspectiveAccountNumber != null && perspectiveAccountNumber.equals(fromNumber)) {
            return movement.getAmount().negate();
        }
        return fromNumber != null ? movement.getAmount().negate() : movement.getAmount();
    }

    private static String accountNumberOf(Account account) {
        return account == null ? null : account.getAccountNumber();
    }
}
