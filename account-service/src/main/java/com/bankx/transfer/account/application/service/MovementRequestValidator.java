package com.bankx.transfer.account.application.service;

import com.bankx.transfer.account.application.dto.request.MovementCreateRequest;
import com.bankx.transfer.account.domain.exception.BusinessException;
import com.bankx.transfer.account.domain.exception.ErrorCode;

public final class MovementRequestValidator {

    private MovementRequestValidator() {
    }

    public static void validate(MovementCreateRequest request) {
        int sign = request.amount().signum();
        boolean hasCounterparty = request.counterpartyAccountNumber() != null;
        boolean hasExternalData = request.externalBankCode() != null || request.externalAccountNumber() != null;

        switch (request.movementType()) {
            case DEPOSIT -> {
                requireSign(sign > 0);
                rejectIf(hasCounterparty || hasExternalData);
            }
            case WITHDRAWAL, PURCHASE, PAYMENT -> {
                requireSign(sign < 0);
                rejectIf(hasCounterparty || hasExternalData);
            }
            case P2P -> {
                requireSign(sign < 0);
                rejectIf(hasExternalData);
                if (!hasCounterparty) {
                    throw new BusinessException(ErrorCode.COUNTERPARTY_REQUIRED);
                }
                if (request.counterpartyAccountNumber().equals(request.accountNumber())) {
                    throw new BusinessException(ErrorCode.SAME_ACCOUNT_TRANSFER);
                }
            }
            case EXTERNAL_TRANSFER -> {
                requireSign(sign != 0);
                rejectIf(hasCounterparty);
                if (request.externalBankCode() == null || request.externalAccountNumber() == null) {
                    throw new BusinessException(ErrorCode.EXTERNAL_BANK_DATA_REQUIRED);
                }
            }
        }
    }

    private static void requireSign(boolean valid) {
        if (!valid) {
            throw new BusinessException(ErrorCode.INVALID_AMOUNT);
        }
    }

    private static void rejectIf(boolean notAllowed) {
        if (notAllowed) {
            throw new BusinessException(ErrorCode.FIELD_NOT_ALLOWED);
        }
    }
}
