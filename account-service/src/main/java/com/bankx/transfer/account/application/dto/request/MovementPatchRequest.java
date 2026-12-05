package com.bankx.transfer.account.application.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MovementPatchRequest(@NotNull @Size(max = 255) String description) {
}
