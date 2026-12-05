package com.bankx.transfer.customer.application.mapper;

import com.bankx.transfer.customer.application.dto.request.ClientCreateRequest;
import com.bankx.transfer.customer.application.dto.request.ClientPatchRequest;
import com.bankx.transfer.customer.application.dto.request.ClientUpdateRequest;
import com.bankx.transfer.customer.application.dto.response.ClientResponse;
import com.bankx.transfer.customer.domain.entity.Client;

public final class ClientMapper {

    private ClientMapper() {
    }

    public static Client toEntity(ClientCreateRequest request, String encodedPassword) {
        Client client = new Client();
        client.setName(request.name().trim());
        client.setGender(request.gender());
        client.setBirthDate(request.birthDate());
        client.setIdentification(request.identification());
        client.setClientId(request.identification());
        client.setAddress(request.address());
        client.setPhone(request.phone());
        client.setPassword(encodedPassword);
        client.setStatus(request.status());
        return client;
    }

    public static void apply(Client client, ClientUpdateRequest request) {
        client.setName(request.name().trim());
        client.setGender(request.gender());
        client.setBirthDate(request.birthDate());
        client.setAddress(request.address());
        client.setPhone(request.phone());
        client.setStatus(request.status());
    }

    public static void apply(Client client, ClientPatchRequest request) {
        if (request.name() != null) {
            client.setName(request.name().trim());
        }
        if (request.gender() != null) {
            client.setGender(request.gender());
        }
        if (request.birthDate() != null) {
            client.setBirthDate(request.birthDate());
        }
        if (request.address() != null) {
            client.setAddress(request.address());
        }
        if (request.phone() != null) {
            client.setPhone(request.phone());
        }
        if (request.status() != null) {
            client.setStatus(request.status());
        }
    }

    public static ClientResponse toResponse(Client client) {
        return new ClientResponse(
                client.getClientId(),
                client.getName(),
                client.getGender(),
                client.getBirthDate(),
                client.getIdentification(),
                client.getAddress(),
                client.getPhone(),
                client.getStatus(),
                client.getCreatedAt(),
                client.getUpdatedAt());
    }
}
