package com.bankx.transfer.account.application.dto.response;

public record MovementCreationResult(MovementResponse movement, boolean replayed) {
}
