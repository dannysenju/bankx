package com.bankx.transfer.customer.application.dto.request;

import com.bankx.transfer.customer.domain.enums.ClientStatus;
import com.bankx.transfer.customer.domain.enums.Gender;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ClientUpdateRequest(
        @NotBlank @Size(max = 200) String name,
        @NotNull Gender gender,
        @NotNull @Past LocalDate birthDate,
        @Size(max = 255) String address,
        @NotBlank @Pattern(regexp = ValidationPatterns.PHONE, message = ValidationPatterns.PHONE_MESSAGE) String phone,
        @NotNull ClientStatus status) {
}
