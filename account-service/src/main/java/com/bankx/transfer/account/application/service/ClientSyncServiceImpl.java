package com.bankx.transfer.account.application.service;

import com.bankx.transfer.account.application.event.ClientEventMessage;
import com.bankx.transfer.account.domain.entity.Account;
import com.bankx.transfer.account.domain.entity.Client;
import com.bankx.transfer.account.domain.enums.AccountStatus;
import com.bankx.transfer.account.domain.enums.ClientStatus;
import com.bankx.transfer.account.domain.repository.AccountRepository;
import com.bankx.transfer.account.domain.repository.ClientRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Default implementation of {@link ClientSyncService}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ClientSyncServiceImpl implements ClientSyncService {
    private final ClientRepository clientRepository;
    private final AccountRepository accountRepository;

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public void apply(ClientEventMessage event) {
        Client client = clientRepository.findByClientId(event.clientId())
                .orElseGet(Client::new);

        client.setClientId(event.clientId());
        client.setName(event.name());
        client.setStatus(event.status());
        clientRepository.save(client);

        if (ClientStatus.INACTIVE.equals(event.status())) {
            deactivateAccounts(event.clientId());
        }

        log.info("Applied {} event {} for client {}", event.eventType(), event.eventId(), event.clientId());
    }

    private void deactivateAccounts(String clientId) {
        List<Account> accounts = accountRepository.findAllByClientIdAndStatus(clientId, AccountStatus.ACTIVE);

        accounts.forEach(account -> account.setStatus(AccountStatus.INACTIVE));
        accountRepository.saveAll(accounts);
    }
}
