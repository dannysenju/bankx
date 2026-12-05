package com.bankx.transfer.account.domain.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum AccountType {
    SAVINGS("89"),
    CHECKING("57"),
    WALLET("31");

    private final String numberPrefix;
}
