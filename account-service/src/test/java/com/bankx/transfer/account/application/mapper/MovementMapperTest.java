package com.bankx.transfer.account.application.mapper;

import com.bankx.transfer.account.application.dto.response.MovementResponse;
import com.bankx.transfer.account.domain.entity.Account;
import com.bankx.transfer.account.domain.entity.Movement;
import com.bankx.transfer.account.domain.enums.MovementType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class MovementMapperTest {

    @Test
    void shouldMapBothAccountsForTransfer() {
        Movement movement = new Movement();

        movement.setId(3L);
        movement.setMovementType(MovementType.P2P);
        movement.setAmount(new BigDecimal("50.00"));
        movement.setFromAccount(account("8900000001"));
        movement.setToAccount(account("5700000001"));
        movement.setFromBalanceAfter(new BigDecimal("950.00"));
        movement.setToBalanceAfter(new BigDecimal("150.00"));

        MovementResponse response = MovementMapper.toResponse(movement);

        assertThat(response.fromAccountNumber()).isEqualTo("8900000001");
        assertThat(response.toAccountNumber()).isEqualTo("5700000001");
        assertThat(response.fromBalanceAfter()).isEqualByComparingTo("950.00");
        assertThat(response.toBalanceAfter()).isEqualByComparingTo("150.00");
    }

    @Test
    void shouldMapExternalOriginWithoutSourceAccount() {
        Movement movement = new Movement();

        movement.setMovementType(MovementType.EXTERNAL_TRANSFER);
        movement.setAmount(new BigDecimal("80.00"));
        movement.setToAccount(account("8900000001"));
        movement.setExternalBankCode("BANKY");
        movement.setExternalAccountNumber("ES9121000418450200051332");

        MovementResponse response = MovementMapper.toResponse(movement);

        assertThat(response.fromAccountNumber()).isNull();
        assertThat(response.externalBankCode()).isEqualTo("BANKY");
        assertThat(response.externalAccountNumber()).isEqualTo("ES9121000418450200051332");
    }

    private Account account(String number) {
        Account account = new Account();

        account.setAccountNumber(number);
        return account;
    }
}
