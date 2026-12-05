package com.bankx.transfer.customer.application.dto.request;

import com.bankx.transfer.customer.domain.enums.ClientStatus;
import com.bankx.transfer.customer.domain.enums.Gender;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ClientPatchRequest(
        @Size(min = 1, max = 200) String name,
        Gender gender,
        @Past LocalDate birthDate,
        @Size(max = 255) String address,
        @Pattern(regexp = ValidationPatterns.PHONE, message = ValidationPatterns.PHONE_MESSAGE) String phone,
        @Size(min = 4, max = 72) String password,
        ClientStatus status) {
}
