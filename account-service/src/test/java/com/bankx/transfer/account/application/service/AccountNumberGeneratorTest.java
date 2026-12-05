package com.bankx.transfer.account.application.service;

import com.bankx.transfer.account.domain.entity.AccountNumberSequence;
import com.bankx.transfer.account.domain.enums.AccountType;
import com.bankx.transfer.account.domain.exception.BusinessException;
import com.bankx.transfer.account.domain.exception.ErrorCode;
import com.bankx.transfer.account.domain.repository.AccountNumberSequenceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountNumberGeneratorTest {

    @Mock
    private AccountNumberSequenceRepository sequenceRepository;
    @InjectMocks
    private AccountNumberGenerator generator;

    @ParameterizedTest
    @CsvSource({
            "SAVINGS, 0, 8900000001",
            "CHECKING, 41, 5700000042",
            "WALLET, 99999998, 3199999999"
    })
    void shouldBuildTenDigitNumberWithTypePrefix(AccountType type, long lastNumber, String expected) {
        AccountNumberSequence sequence = sequence(type, lastNumber);

        when(sequenceRepository.findByIdForUpdate(type)).thenReturn(Optional.of(sequence));

        String number = generator.next(type);

        assertThat(number).isEqualTo(expected).hasSize(10);
        assertThat(sequence.getLastNumber()).isEqualTo(lastNumber + 1);
    }

    @Test
    void shouldFailWhenSequenceIsExhausted() {
        AccountNumberSequence sequence = sequence(AccountType.SAVINGS, AccountNumberGenerator.MAX_SEQUENCE);

        when(sequenceRepository.findByIdForUpdate(AccountType.SAVINGS)).thenReturn(Optional.of(sequence));
        assertThatThrownBy(() -> generator.next(AccountType.SAVINGS))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.ACCOUNT_NUMBER_EXHAUSTED);
        assertThat(sequence.getLastNumber()).isEqualTo(AccountNumberGenerator.MAX_SEQUENCE);
    }

    @Test
    void shouldFailWhenSequenceRowIsMissing() {
        when(sequenceRepository.findByIdForUpdate(AccountType.WALLET)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> generator.next(AccountType.WALLET))
                .isInstanceOf(IllegalStateException.class);
    }

    private AccountNumberSequence sequence(AccountType type, long lastNumber) {
        AccountNumberSequence sequence = new AccountNumberSequence();

        sequence.setAccountType(type);
        sequence.setLastNumber(lastNumber);
        return sequence;
    }
}
