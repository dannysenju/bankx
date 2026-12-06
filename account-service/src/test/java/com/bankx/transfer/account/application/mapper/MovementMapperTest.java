package com.bankx.transfer.account.application.mapper;

import com.bankx.transfer.account.application.dto.response.MovementResponse;
import com.bankx.transfer.account.domain.entity.Account;
import com.bankx.transfer.account.domain.entity.Movement;
import com.bankx.transfer.account.domain.enums.MovementType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class MovementMapperTest {

    private static final String SOURCE = "8900000001";
    private static final String TARGET = "5700000001";

    @Test
    void shouldMapBothAccountsForTransfer() {
        MovementResponse response = MovementMapper.toResponse(p2p());

        assertThat(response.fromAccountNumber()).isEqualTo(SOURCE);
        assertThat(response.toAccountNumber()).isEqualTo(TARGET);
        assertThat(response.fromBalanceAfter()).isEqualByComparingTo("950.00");
        assertThat(response.toBalanceAfter()).isEqualByComparingTo("150.00");
    }

    @Test
    void shouldSignTransferFromEachAccountPerspective() {
        Movement movement = p2p();

        assertThat(MovementMapper.signedAmount(movement, SOURCE)).isEqualByComparingTo("-50.00");
        assertThat(MovementMapper.signedAmount(movement, TARGET)).isEqualByComparingTo("50.00");
        assertThat(MovementMapper.signedAmount(movement, null)).isEqualByComparingTo("-50.00");
    }

    @Test
    void shouldSignCreditPositiveAndDebitNegative() {
        Movement deposit = new Movement();
        deposit.setAmount(new BigDecimal("600.00"));
        deposit.setToAccount(account(TARGET));
        Movement withdrawal = new Movement();
        withdrawal.setAmount(new BigDecimal("575.00"));
        withdrawal.setFromAccount(account(SOURCE));

        assertThat(MovementMapper.signedAmount(deposit, null)).isEqualByComparingTo("600.00");
        assertThat(MovementMapper.signedAmount(withdrawal, null)).isEqualByComparingTo("-575.00");
    }

    @Test
    void shouldMapExternalOriginWithoutSourceAccount() {
        Movement movement = new Movement();
        movement.setMovementType(MovementType.EXTERNAL_TRANSFER);
        movement.setAmount(new BigDecimal("80.00"));
        movement.setToAccount(account(SOURCE));
        movement.setExternalBankCode("BANKY");
        movement.setExternalAccountNumber("ES9121000418450200051332");

        MovementResponse response = MovementMapper.toResponse(movement, SOURCE);

        assertThat(response.fromAccountNumber()).isNull();
        assertThat(response.signedAmount()).isEqualByComparingTo("80.00");
        assertThat(response.externalBankCode()).isEqualTo("BANKY");
        assertThat(response.externalAccountNumber()).isEqualTo("ES9121000418450200051332");
    }

    private Movement p2p() {
        Movement movement = new Movement();
        movement.setId(3L);
        movement.setMovementType(MovementType.P2P);
        movement.setAmount(new BigDecimal("50.00"));
        movement.setFromAccount(account(SOURCE));
        movement.setToAccount(account(TARGET));
        movement.setFromBalanceAfter(new BigDecimal("950.00"));
        movement.setToBalanceAfter(new BigDecimal("150.00"));
        return movement;
    }

    private Account account(String number) {
        Account account = new Account();
        account.setAccountNumber(number);
        return account;
    }
}
