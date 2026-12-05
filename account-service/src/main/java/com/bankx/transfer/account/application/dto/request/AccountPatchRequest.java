package com.bankx.transfer.account.application.dto.request;

import com.bankx.transfer.account.domain.enums.AccountStatus;
import jakarta.validation.constraints.NotNull;

public record AccountPatchRequest(@NotNull AccountStatus status) {
}
