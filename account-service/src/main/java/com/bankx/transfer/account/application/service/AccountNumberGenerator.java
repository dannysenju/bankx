package com.bankx.transfer.account.application.service;

import com.bankx.transfer.account.domain.entity.AccountNumberSequence;
import com.bankx.transfer.account.domain.enums.AccountType;
import com.bankx.transfer.account.domain.exception.BusinessException;
import com.bankx.transfer.account.domain.exception.ErrorCode;
import com.bankx.transfer.account.domain.repository.AccountNumberSequenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AccountNumberGenerator {

    public static final long MAX_SEQUENCE = 99_999_999L;
    private static final String SEQUENCE_FORMAT = "%08d";

    private final AccountNumberSequenceRepository sequenceRepository;

    @Transactional(propagation = Propagation.MANDATORY)
    public String next(AccountType accountType) {
        AccountNumberSequence sequence = sequenceRepository.findByIdForUpdate(accountType)
                .orElseThrow(() -> new IllegalStateException("Missing account number sequence for " + accountType));
        long next = sequence.getLastNumber() + 1L;

        if (next > MAX_SEQUENCE) {
            throw new BusinessException(ErrorCode.ACCOUNT_NUMBER_EXHAUSTED);
        }

        sequence.setLastNumber(next);
        return accountType.getNumberPrefix() + String.format(SEQUENCE_FORMAT, Long.valueOf(next));
    }
}
