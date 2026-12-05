package com.bankx.transfer.customer.application.dto.response;

import com.bankx.transfer.customer.domain.enums.ClientStatus;
import com.bankx.transfer.customer.domain.enums.Gender;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ClientResponse(
        String clientId,
        String name,
        Gender gender,
        LocalDate birthDate,
        String identification,
        String address,
        String phone,
        ClientStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
