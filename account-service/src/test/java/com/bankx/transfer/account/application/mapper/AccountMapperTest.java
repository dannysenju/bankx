package com.bankx.transfer.account.application.mapper;

import com.bankx.transfer.account.application.dto.request.AccountCreateRequest;
import com.bankx.transfer.account.application.dto.response.AccountResponse;
import com.bankx.transfer.account.domain.entity.Account;
import com.bankx.transfer.account.domain.enums.AccountStatus;
import com.bankx.transfer.account.domain.enums.AccountType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class AccountMapperTest {

    @Test
    void shouldStartAvailableBalanceAtInitialBalanceWithTwoDecimals() {
        AccountCreateRequest request = new AccountCreateRequest("1061715643", AccountType.CHECKING,
                new BigDecimal("100"), AccountStatus.ACTIVE);
        Account account = AccountMapper.toEntity(request, "5700000001");

        assertThat(account.getAccountNumber()).isEqualTo("5700000001");
        assertThat(account.getInitialBalance()).isEqualTo(new BigDecimal("100.00"));
        assertThat(account.getAvailableBalance()).isEqualTo(new BigDecimal("100.00"));
        assertThat(account.getClientId()).isEqualTo("1061715643");
    }

    @Test
    void shouldMapAccountToResponse() {
        Account account = AccountMapper.toEntity(new AccountCreateRequest("1061715643", AccountType.SAVINGS,
                new BigDecimal("540.5"), AccountStatus.ACTIVE), "8900000002");
        AccountResponse response = AccountMapper.toResponse(account);

        assertThat(response.accountNumber()).isEqualTo("8900000002");
        assertThat(response.accountType()).isEqualTo(AccountType.SAVINGS);
        assertThat(response.availableBalance()).isEqualTo(new BigDecimal("540.50"));
        assertThat(response.status()).isEqualTo(AccountStatus.ACTIVE);
    }
}
