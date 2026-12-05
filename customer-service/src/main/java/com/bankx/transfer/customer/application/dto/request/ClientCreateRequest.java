package com.bankx.transfer.customer.application.dto.request;

import com.bankx.transfer.customer.domain.enums.ClientStatus;
import com.bankx.transfer.customer.domain.enums.Gender;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ClientCreateRequest(
        @NotBlank @Size(max = 200) String name,
        @NotNull Gender gender,
        @NotNull @Past LocalDate birthDate,
        @NotBlank @Pattern(regexp = ValidationPatterns.IDENTIFICATION, message = ValidationPatterns.IDENTIFICATION_MESSAGE)
        String identification,
        @Size(max = 255) String address,
        @NotBlank @Pattern(regexp = ValidationPatterns.PHONE, message = ValidationPatterns.PHONE_MESSAGE) String phone,
        @NotBlank @Size(min = 4, max = 72) String password,
        @NotNull ClientStatus status) {
}
