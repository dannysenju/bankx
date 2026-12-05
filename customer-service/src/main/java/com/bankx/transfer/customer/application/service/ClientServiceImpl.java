package com.bankx.transfer.customer.application.service;

import com.bankx.transfer.customer.application.dto.request.ClientCreateRequest;
import com.bankx.transfer.customer.application.dto.request.ClientPatchRequest;
import com.bankx.transfer.customer.application.dto.request.ClientUpdateRequest;
import com.bankx.transfer.customer.application.dto.response.ClientResponse;
import com.bankx.transfer.customer.application.dto.response.PageResponse;
import com.bankx.transfer.customer.application.event.ClientEventType;
import com.bankx.transfer.customer.application.mapper.ClientMapper;
import com.bankx.transfer.customer.domain.entity.Client;
import com.bankx.transfer.customer.domain.enums.ClientStatus;
import com.bankx.transfer.customer.domain.exception.BusinessException;
import com.bankx.transfer.customer.domain.exception.ErrorCode;
import com.bankx.transfer.customer.domain.repository.ClientRepository;
import com.bankx.transfer.customer.domain.repository.PersonRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Default implementation of {@link ClientService}. Every change to a client is recorded in the outbox
 * within the same transaction so that the account service is notified asynchronously.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ClientServiceImpl implements ClientService {

    private final ClientRepository clientRepository;
    private final PersonRepository personRepository;
    private final PasswordEncoder passwordEncoder;
    private final OutboxService outboxService;

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public ClientResponse create(ClientCreateRequest request) {
        if (personRepository.existsByIdentification(request.identification())) {
            throw new BusinessException(ErrorCode.CLIENT_ALREADY_EXISTS);
        }

        Client client = ClientMapper.toEntity(request, passwordEncoder.encode(request.password()));

        Client saved = clientRepository.saveAndFlush(client);
        outboxService.record(ClientEventType.CLIENT_CREATED, saved);
        return ClientMapper.toResponse(saved);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ClientResponse findByClientId(String clientId) {
        return ClientMapper.toResponse(getClient(clientId));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PageResponse<ClientResponse> findAll(Pageable pageable) {
        return PageResponse.from(clientRepository.findAll(pageable).map(ClientMapper::toResponse));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public ClientResponse update(String clientId, ClientUpdateRequest request) {
        Client client = getClient(clientId);

        ClientMapper.apply(client, request);
        return saveChanges(client, ClientEventType.CLIENT_UPDATED);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public ClientResponse patch(String clientId, ClientPatchRequest request) {
        Client client = getClient(clientId);

        ClientMapper.apply(client, request);

        if (request.password() != null) {
            client.setPassword(passwordEncoder.encode(request.password()));
        }

        return saveChanges(client, ClientEventType.CLIENT_UPDATED);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public void delete(String clientId) {
        Client client = getClient(clientId);

        if (client.getStatus() == ClientStatus.INACTIVE) {
            return;
        }

        client.setStatus(ClientStatus.INACTIVE);
        saveChanges(client, ClientEventType.CLIENT_DELETED);
    }

    private ClientResponse saveChanges(Client client, ClientEventType eventType) {
        Client saved = clientRepository.saveAndFlush(client);

        outboxService.record(eventType, saved);
        return ClientMapper.toResponse(saved);
    }

    private Client getClient(String clientId) {
        return clientRepository.findByClientId(clientId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CLIENT_NOT_FOUND));
    }
}
