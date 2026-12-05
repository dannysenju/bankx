package com.bankx.transfer.customer.application.dto.request;

public final class ValidationPatterns {

    public static final String IDENTIFICATION = "^\\d{6,20}$";
    public static final String IDENTIFICATION_MESSAGE = "must contain between 6 and 20 digits";
    public static final String PHONE = "^\\+?\\d{7,15}$";
    public static final String PHONE_MESSAGE = "must contain between 7 and 15 digits and may start with +";

    private ValidationPatterns() {
    }
}
