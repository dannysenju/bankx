package com.bankx.transfer.account.application.service;

import com.bankx.transfer.account.application.dto.request.MovementCreateRequest;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class RequestFingerprint {

    private static final String SEPARATOR = "|";

    private RequestFingerprint() {
    }

    public static String of(MovementCreateRequest request) {
        String canonical = Stream.of(
                        request.accountNumber(),
                        request.movementType().name(),
                        request.amount().stripTrailingZeros().toPlainString(),
                        request.counterpartyAccountNumber(),
                        request.externalBankCode(),
                        request.externalAccountNumber(),
                        request.description())
                .map(value -> Objects.toString(value, ""))
                .collect(Collectors.joining(SEPARATOR));
        return sha256(canonical);
    }

    private static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
