package com.bankx.transfer.customer.application.service;

import com.bankx.transfer.customer.application.dto.request.ClientCreateRequest;
import com.bankx.transfer.customer.application.dto.request.ClientPatchRequest;
import com.bankx.transfer.customer.application.dto.request.ClientUpdateRequest;
import com.bankx.transfer.customer.application.dto.response.ClientResponse;
import com.bankx.transfer.customer.application.dto.response.PageResponse;
import com.bankx.transfer.customer.application.event.ClientEventType;
import com.bankx.transfer.customer.domain.entity.Client;
import com.bankx.transfer.customer.domain.enums.ClientStatus;
import com.bankx.transfer.customer.domain.enums.Gender;
import com.bankx.transfer.customer.domain.exception.BusinessException;
import com.bankx.transfer.customer.domain.exception.ErrorCode;
import com.bankx.transfer.customer.domain.repository.ClientRepository;
import com.bankx.transfer.customer.domain.repository.PersonRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class ClientServiceImplTest {

    private static final String CLIENT_ID = "1061715643";

    @Mock
    private ClientRepository clientRepository;
    @Mock
    private PersonRepository personRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private OutboxService outboxService;
    @InjectMocks
    private ClientServiceImpl clientService;

    @Test
    void shouldCreateClientWithHashedPasswordAndRecordEvent() {
        ClientCreateRequest request = new ClientCreateRequest("Jose Lema", Gender.M, LocalDate.of(1985, 3, 12),
                CLIENT_ID, "Otavalo sn y principal", "098254785", "1234", ClientStatus.ACTIVE);

        when(personRepository.existsByIdentification(CLIENT_ID)).thenReturn(false);
        when(passwordEncoder.encode("1234")).thenReturn("hashed");
        when(clientRepository.saveAndFlush(any(Client.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ClientResponse response = clientService.create(request);
        ArgumentCaptor<Client> captor = ArgumentCaptor.forClass(Client.class);

        verify(clientRepository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getPassword()).isEqualTo("hashed");
        assertThat(captor.getValue().getClientId()).isEqualTo(CLIENT_ID);
        assertThat(response.clientId()).isEqualTo(CLIENT_ID);
        verify(outboxService).record(ClientEventType.CLIENT_CREATED, captor.getValue());
    }

    @Test
    void shouldRejectCreationWhenIdentificationExists() {
        ClientCreateRequest request = new ClientCreateRequest("Jose Lema", Gender.M, LocalDate.of(1985, 3, 12),
                CLIENT_ID, null, "098254785", "1234", ClientStatus.ACTIVE);

        when(personRepository.existsByIdentification(CLIENT_ID)).thenReturn(true);

        assertThatThrownBy(() -> clientService.create(request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.CLIENT_ALREADY_EXISTS);
        verify(clientRepository, never()).saveAndFlush(any());
        verifyNoInteractions(outboxService);
    }

    @Test
    void shouldReturnClientWhenFound() {
        when(clientRepository.findByClientId(CLIENT_ID)).thenReturn(Optional.of(client(ClientStatus.ACTIVE)));

        assertThat(clientService.findByClientId(CLIENT_ID).name()).isEqualTo("Jose Lema");
    }

    @Test
    void shouldThrowNotFoundWhenClientDoesNotExist() {
        when(clientRepository.findByClientId(CLIENT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> clientService.findByClientId(CLIENT_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.CLIENT_NOT_FOUND);
    }

    @Test
    void shouldReturnPageOfClients() {
        PageRequest pageable = PageRequest.of(0, 20);

        when(clientRepository.findAll(pageable))
                .thenReturn(new PageImpl<>(List.of(client(ClientStatus.ACTIVE)), pageable, 1));

        PageResponse<ClientResponse> page = clientService.findAll(pageable);

        assertThat(page.content()).hasSize(1);
        assertThat(page.totalElements()).isEqualTo(1);
    }

    @Test
    void shouldReplaceEditableFieldsAndRecordEvent() {
        Client client = client(ClientStatus.ACTIVE);

        when(clientRepository.findByClientId(CLIENT_ID)).thenReturn(Optional.of(client));
        when(clientRepository.saveAndFlush(client)).thenReturn(client);
        ClientUpdateRequest request = new ClientUpdateRequest("Jose L.", Gender.M, LocalDate.of(1985, 3, 12),
                "New address", "0999999999", ClientStatus.ACTIVE);

        ClientResponse response = clientService.update(CLIENT_ID, request);

        assertThat(response.name()).isEqualTo("Jose L.");
        assertThat(response.address()).isEqualTo("New address");
        verify(outboxService).record(ClientEventType.CLIENT_UPDATED, client);
    }

    @Test
    void shouldApplyOnlyProvidedFieldsAndHashNewPassword() {
        Client client = client(ClientStatus.ACTIVE);

        when(clientRepository.findByClientId(CLIENT_ID)).thenReturn(Optional.of(client));
        when(clientRepository.saveAndFlush(client)).thenReturn(client);
        when(passwordEncoder.encode("newpass")).thenReturn("new-hash");

        ClientPatchRequest request = new ClientPatchRequest(null, null, null, null, "0988888888", "newpass", null);
        ClientResponse response = clientService.patch(CLIENT_ID, request);

        assertThat(response.phone()).isEqualTo("0988888888");
        assertThat(response.name()).isEqualTo("Jose Lema");
        assertThat(client.getPassword()).isEqualTo("new-hash");
        verify(outboxService).record(ClientEventType.CLIENT_UPDATED, client);
    }

    @Test
    void shouldKeepPasswordWhenPatchHasNoPassword() {
        Client client = client(ClientStatus.ACTIVE);

        when(clientRepository.findByClientId(CLIENT_ID)).thenReturn(Optional.of(client));
        when(clientRepository.saveAndFlush(client)).thenReturn(client);

        clientService.patch(CLIENT_ID, new ClientPatchRequest("Jose", null, null, null, null, null, null));

        assertThat(client.getPassword()).isEqualTo("stored-hash");
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void shouldDeactivateClientAndRecordDeletedEvent() {
        Client client = client(ClientStatus.ACTIVE);

        when(clientRepository.findByClientId(CLIENT_ID)).thenReturn(Optional.of(client));
        when(clientRepository.saveAndFlush(client)).thenReturn(client);

        clientService.delete(CLIENT_ID);

        assertThat(client.getStatus()).isEqualTo(ClientStatus.INACTIVE);
        verify(outboxService).record(ClientEventType.CLIENT_DELETED, client);
    }

    @Test
    void shouldIgnoreDeleteWhenClientIsAlreadyInactive() {
        when(clientRepository.findByClientId(CLIENT_ID)).thenReturn(Optional.of(client(ClientStatus.INACTIVE)));

        clientService.delete(CLIENT_ID);

        verify(clientRepository, never()).saveAndFlush(any());
        verifyNoInteractions(outboxService);
    }

    private Client client(ClientStatus status) {
        Client client = new Client();

        client.setClientId(CLIENT_ID);
        client.setIdentification(CLIENT_ID);
        client.setName("Jose Lema");
        client.setGender(Gender.M);
        client.setBirthDate(LocalDate.of(1985, 3, 12));
        client.setPhone("098254785");
        client.setPassword("stored-hash");
        client.setStatus(status);
        return client;
    }
}
