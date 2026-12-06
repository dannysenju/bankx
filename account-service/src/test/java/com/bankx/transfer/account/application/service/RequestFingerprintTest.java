package com.bankx.transfer.account.application.service;

import com.bankx.transfer.account.application.dto.request.MovementCreateRequest;
import com.bankx.transfer.account.domain.enums.MovementType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class RequestFingerprintTest {

    @Test
    void shouldProduceSameHashForEquivalentAmounts() {
        String first = RequestFingerprint.of(request("-575", "ATM"));
        String second = RequestFingerprint.of(request("-575.00", "ATM"));

        assertThat(first).isEqualTo(second).hasSize(64);
    }

    @Test
    void shouldProduceDifferentHashWhenAnyFieldChanges() {
        String base = RequestFingerprint.of(request("-575", "ATM"));

        assertThat(RequestFingerprint.of(request("-576", "ATM"))).isNotEqualTo(base);
        assertThat(RequestFingerprint.of(request("-575", "Branch"))).isNotEqualTo(base);
        assertThat(RequestFingerprint.of(request("-575", null))).isNotEqualTo(base);
    }

    private MovementCreateRequest request(String amount, String description) {
        return new MovementCreateRequest("8900000001", MovementType.WITHDRAWAL, new BigDecimal(amount),
                null, null, null, description);
    }
}
