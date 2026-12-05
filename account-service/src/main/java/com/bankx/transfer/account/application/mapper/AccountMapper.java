package com.bankx.transfer.account.application.mapper;

import com.bankx.transfer.account.application.dto.request.AccountCreateRequest;
import com.bankx.transfer.account.application.dto.response.AccountResponse;
import com.bankx.transfer.account.domain.entity.Account;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class AccountMapper {

    public static final int MONEY_SCALE = 2;

    private AccountMapper() {
    }

    public static Account toEntity(AccountCreateRequest request, String accountNumber) {
        BigDecimal initialBalance = request.initialBalance().setScale(MONEY_SCALE, RoundingMode.UNNECESSARY);
        Account account = new Account();

        account.setAccountNumber(accountNumber);
        account.setAccountType(request.accountType());
        account.setInitialBalance(initialBalance);
        account.setAvailableBalance(initialBalance);
        account.setStatus(request.status());
        account.setClientId(request.clientId());
        return account;
    }

    public static AccountResponse toResponse(Account account) {
        return new AccountResponse(
                account.getAccountNumber(),
                account.getAccountType(),
                account.getInitialBalance(),
                account.getAvailableBalance(),
                account.getStatus(),
                account.getClientId(),
                account.getCreatedAt(),
                account.getUpdatedAt());
    }
}
