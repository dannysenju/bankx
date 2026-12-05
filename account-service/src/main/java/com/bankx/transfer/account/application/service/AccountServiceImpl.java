package com.bankx.transfer.account.application.service;

import com.bankx.transfer.account.application.dto.request.AccountCreateRequest;
import com.bankx.transfer.account.application.dto.request.AccountPatchRequest;
import com.bankx.transfer.account.application.dto.response.AccountResponse;
import com.bankx.transfer.account.application.dto.response.PageResponse;
import com.bankx.transfer.account.application.mapper.AccountMapper;
import com.bankx.transfer.account.domain.entity.Account;
import com.bankx.transfer.account.domain.entity.Client;
import com.bankx.transfer.account.domain.enums.AccountStatus;
import com.bankx.transfer.account.domain.enums.ClientStatus;
import com.bankx.transfer.account.domain.exception.BusinessException;
import com.bankx.transfer.account.domain.exception.ErrorCode;
import com.bankx.transfer.account.domain.repository.AccountRepository;
import com.bankx.transfer.account.domain.repository.ClientRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Default implementation of {@link AccountService}. Client data comes from the local copy kept in sync
 * with the customer service through asynchronous events.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AccountServiceImpl implements AccountService {

    private final AccountRepository accountRepository;
    private final ClientRepository clientRepository;
    private final AccountNumberGenerator accountNumberGenerator;

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public AccountResponse create(AccountCreateRequest request) {
        ensureClientIsActive(request.clientId());

        String accountNumber = accountNumberGenerator.next(request.accountType());
        Account saved = accountRepository.saveAndFlush(AccountMapper.toEntity(request, accountNumber));

        return AccountMapper.toResponse(saved);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public AccountResponse findByAccountNumber(String accountNumber) {
        return AccountMapper.toResponse(getAccount(accountNumber));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PageResponse<AccountResponse> findAll(String clientId, Pageable pageable) {
        Page<Account> page = clientId == null || clientId.isBlank() ? accountRepository.findAll(pageable) : accountRepository.findByClientId(clientId, pageable);

        return PageResponse.from(page.map(AccountMapper::toResponse));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public AccountResponse patch(String accountNumber, AccountPatchRequest request) {
        Account account = getAccount(accountNumber);

        if (request.status() == AccountStatus.ACTIVE) {
            ensureClientIsActive(account.getClientId());
        }

        account.setStatus(request.status());
        return AccountMapper.toResponse(accountRepository.saveAndFlush(account));
    }

    private void ensureClientIsActive(String clientId) {
        Client client = clientRepository.findByClientId(clientId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CLIENT_NOT_FOUND));

        if (client.getStatus() != ClientStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.CLIENT_INACTIVE);
        }
    }

    private Account getAccount(String accountNumber) {
        return accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new BusinessException(ErrorCode.ACCOUNT_NOT_FOUND));
    }
}
