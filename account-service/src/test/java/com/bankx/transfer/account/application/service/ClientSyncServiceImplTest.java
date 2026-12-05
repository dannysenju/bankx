package com.bankx.transfer.account.application.service;

import com.bankx.transfer.account.application.event.ClientEventMessage;
import com.bankx.transfer.account.application.event.ClientEventType;
import com.bankx.transfer.account.domain.entity.Account;
import com.bankx.transfer.account.domain.entity.Client;
import com.bankx.transfer.account.domain.enums.AccountStatus;
import com.bankx.transfer.account.domain.enums.ClientStatus;
import com.bankx.transfer.account.domain.repository.AccountRepository;
import com.bankx.transfer.account.domain.repository.ClientRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClientSyncServiceImplTest {

    private static final String CLIENT_ID = "1061715643";

    @Mock
    private ClientRepository clientRepository;
    @Mock
    private AccountRepository accountRepository;
    @InjectMocks
    private ClientSyncServiceImpl clientSyncService;

    @Test
    void shouldCreateLocalClientWhenItDoesNotExist() {
        when(clientRepository.findByClientId(CLIENT_ID)).thenReturn(Optional.empty());

        clientSyncService.apply(event(ClientEventType.CLIENT_CREATED, ClientStatus.ACTIVE));

        ArgumentCaptor<Client> captor = ArgumentCaptor.forClass(Client.class);

        verify(clientRepository).save(captor.capture());
        assertThat(captor.getValue().getClientId()).isEqualTo(CLIENT_ID);
        assertThat(captor.getValue().getName()).isEqualTo("Jose Lema");
        assertThat(captor.getValue().getStatus()).isEqualTo(ClientStatus.ACTIVE);
        verifyNoInteractions(accountRepository);
    }

    @Test
    void shouldUpdateExistingClientWhenEventIsRepeated() {
        Client existing = new Client();

        existing.setId(5L);
        existing.setClientId(CLIENT_ID);
        existing.setName("Old name");
        existing.setStatus(ClientStatus.ACTIVE);
        when(clientRepository.findByClientId(CLIENT_ID)).thenReturn(Optional.of(existing));

        clientSyncService.apply(event(ClientEventType.CLIENT_UPDATED, ClientStatus.ACTIVE));

        verify(clientRepository).save(existing);
        assertThat(existing.getId()).isEqualTo(5L);
        assertThat(existing.getName()).isEqualTo("Jose Lema");
    }

    @Test
    void shouldDeactivateActiveAccountsWhenClientBecomesInactive() {
        when(clientRepository.findByClientId(CLIENT_ID)).thenReturn(Optional.of(new Client()));

        Account first = account();
        Account second = account();

        when(accountRepository.findAllByClientIdAndStatus(CLIENT_ID, AccountStatus.ACTIVE))
                .thenReturn(List.of(first, second));

        clientSyncService.apply(event(ClientEventType.CLIENT_DELETED, ClientStatus.INACTIVE));

        assertThat(first.getStatus()).isEqualTo(AccountStatus.INACTIVE);
        assertThat(second.getStatus()).isEqualTo(AccountStatus.INACTIVE);
        verify(accountRepository).saveAll(List.of(first, second));
        verify(clientRepository).save(any(Client.class));
    }

    private ClientEventMessage event(ClientEventType type, ClientStatus status) {
        return new ClientEventMessage("e1", type, CLIENT_ID, "Jose Lema", status, OffsetDateTime.now());
    }

    private Account account() {
        Account account = new Account();

        account.setClientId(CLIENT_ID);
        account.setStatus(AccountStatus.ACTIVE);
        return account;
    }
}
