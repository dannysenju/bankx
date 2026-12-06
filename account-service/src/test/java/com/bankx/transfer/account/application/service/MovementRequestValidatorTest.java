package com.bankx.transfer.account.application.service;

import com.bankx.transfer.account.application.dto.request.MovementCreateRequest;
import com.bankx.transfer.account.domain.enums.MovementType;
import com.bankx.transfer.account.domain.exception.BusinessException;
import com.bankx.transfer.account.domain.exception.ErrorCode;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MovementRequestValidatorTest {

    private static final String ACCOUNT = "8900000001";
    private static final String OTHER = "5700000001";

    static Stream<Arguments> validRequests() {
        return Stream.of(
                Arguments.of(request(MovementType.DEPOSIT, "600", null, null, null)),
                Arguments.of(request(MovementType.WITHDRAWAL, "-575", null, null, null)),
                Arguments.of(request(MovementType.PURCHASE, "-10.50", null, null, null)),
                Arguments.of(request(MovementType.PAYMENT, "-99.99", null, null, null)),
                Arguments.of(request(MovementType.P2P, "-50", OTHER, null, null)),
                Arguments.of(request(MovementType.EXTERNAL_TRANSFER, "80", null, "BANKY", "ES9121000418")),
                Arguments.of(request(MovementType.EXTERNAL_TRANSFER, "-80", null, "BANKY", "ES9121000418")));
    }

    static Stream<Arguments> invalidRequests() {
        return Stream.of(
                Arguments.of(request(MovementType.DEPOSIT, "-600", null, null, null), ErrorCode.INVALID_AMOUNT),
                Arguments.of(request(MovementType.DEPOSIT, "0", null, null, null), ErrorCode.INVALID_AMOUNT),
                Arguments.of(request(MovementType.WITHDRAWAL, "575", null, null, null), ErrorCode.INVALID_AMOUNT),
                Arguments.of(request(MovementType.PURCHASE, "0.00", null, null, null), ErrorCode.INVALID_AMOUNT),
                Arguments.of(request(MovementType.P2P, "50", OTHER, null, null), ErrorCode.INVALID_AMOUNT),
                Arguments.of(request(MovementType.EXTERNAL_TRANSFER, "0", null, "BANKY", "ES91"), ErrorCode.INVALID_AMOUNT),
                Arguments.of(request(MovementType.DEPOSIT, "600", OTHER, null, null), ErrorCode.FIELD_NOT_ALLOWED),
                Arguments.of(request(MovementType.WITHDRAWAL, "-5", null, "BANKY", null), ErrorCode.FIELD_NOT_ALLOWED),
                Arguments.of(request(MovementType.P2P, "-50", OTHER, "BANKY", "ES91"), ErrorCode.FIELD_NOT_ALLOWED),
                Arguments.of(request(MovementType.EXTERNAL_TRANSFER, "80", OTHER, "BANKY", "ES91"), ErrorCode.FIELD_NOT_ALLOWED),
                Arguments.of(request(MovementType.P2P, "-50", null, null, null), ErrorCode.COUNTERPARTY_REQUIRED),
                Arguments.of(request(MovementType.P2P, "-50", ACCOUNT, null, null), ErrorCode.SAME_ACCOUNT_TRANSFER),
                Arguments.of(request(MovementType.EXTERNAL_TRANSFER, "80", null, "BANKY", null),
                        ErrorCode.EXTERNAL_BANK_DATA_REQUIRED),
                Arguments.of(request(MovementType.EXTERNAL_TRANSFER, "80", null, null, "ES91"),
                        ErrorCode.EXTERNAL_BANK_DATA_REQUIRED));
    }

    @ParameterizedTest
    @MethodSource("validRequests")
    void shouldAcceptValidCombinations(MovementCreateRequest request) {
        assertThatCode(() -> MovementRequestValidator.validate(request)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @MethodSource("invalidRequests")
    void shouldRejectInvalidCombinations(MovementCreateRequest request, ErrorCode expected) {
        assertThatThrownBy(() -> MovementRequestValidator.validate(request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(expected);
    }

    private static MovementCreateRequest request(MovementType type, String amount, String counterparty,
                                                 String bankCode, String externalAccount) {
        return new MovementCreateRequest(ACCOUNT, type, new BigDecimal(amount), counterparty, bankCode,
                externalAccount, null);
    }
}
