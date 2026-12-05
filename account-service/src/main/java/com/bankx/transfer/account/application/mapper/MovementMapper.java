package com.bankx.transfer.account.application.mapper;

import com.bankx.transfer.account.application.dto.response.MovementResponse;
import com.bankx.transfer.account.domain.entity.Account;
import com.bankx.transfer.account.domain.entity.Movement;

public final class MovementMapper {

    private MovementMapper() {
    }

    public static MovementResponse toResponse(Movement movement) {
        return new MovementResponse(
                movement.getId(),
                movement.getMovementType(),
                movement.getAmount(),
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

    private static String accountNumberOf(Account account) {
        return account == null ? null : account.getAccountNumber();
    }
}
