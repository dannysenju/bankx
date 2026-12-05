package com.bankx.transfer.account.application.service;

import com.bankx.transfer.account.application.dto.request.AccountCreateRequest;
import com.bankx.transfer.account.application.dto.request.AccountPatchRequest;
import com.bankx.transfer.account.application.dto.response.AccountResponse;
import com.bankx.transfer.account.application.dto.response.PageResponse;
import com.bankx.transfer.account.domain.entity.Account;
import com.bankx.transfer.account.domain.entity.Client;
import com.bankx.transfer.account.domain.enums.AccountStatus;
import com.bankx.transfer.account.domain.enums.AccountType;
import com.bankx.transfer.account.domain.enums.ClientStatus;
import com.bankx.transfer.account.domain.exception.BusinessException;
import com.bankx.transfer.account.domain.exception.ErrorCode;
import com.bankx.transfer.account.domain.repository.AccountRepository;
import com.bankx.transfer.account.domain.repository.ClientRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceImplTest {

    private static final String CLIENT_ID = "1061715643";
    private static final String ACCOUNT_NUMBER = "8900000001";

    @Mock
    private AccountRepository accountRepository;
    @Mock
    private ClientRepository clientRepository;
    @Mock
    private AccountNumberGenerator accountNumberGenerator;
    @InjectMocks
    private AccountServiceImpl accountService;

    @Test
    void shouldCreateAccountWithGeneratedNumberAndInitialBalanceAsAvailable() {
        when(clientRepository.findByClientId(CLIENT_ID)).thenReturn(Optional.of(client(ClientStatus.ACTIVE)));
        when(accountNumberGenerator.next(AccountType.SAVINGS)).thenReturn(ACCOUNT_NUMBER);
        when(accountRepository.saveAndFlush(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AccountResponse response = accountService.create(new AccountCreateRequest(CLIENT_ID, AccountType.SAVINGS,
                new BigDecimal("2000"), AccountStatus.ACTIVE));

        assertThat(response.accountNumber()).isEqualTo(ACCOUNT_NUMBER);
        assertThat(response.initialBalance()).isEqualByComparingTo("2000.00");
        assertThat(response.availableBalance()).isEqualByComparingTo("2000.00");
        assertThat(response.clientId()).isEqualTo(CLIENT_ID);
    }

    @Test
    void shouldRejectAccountWhenClientIsUnknown() {
        when(clientRepository.findByClientId(CLIENT_ID)).thenReturn(Optional.empty());

        AccountCreateRequest request = new AccountCreateRequest(CLIENT_ID, AccountType.SAVINGS, BigDecimal.TEN, AccountStatus.ACTIVE);

        assertThatThrownBy(() -> accountService.create(request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.CLIENT_NOT_FOUND);
        verifyNoInteractions(accountNumberGenerator);
    }

    @Test
    void shouldRejectAccountWhenClientIsInactive() {
        when(clientRepository.findByClientId(CLIENT_ID)).thenReturn(Optional.of(client(ClientStatus.INACTIVE)));

        AccountCreateRequest request = new AccountCreateRequest(CLIENT_ID, AccountType.CHECKING, BigDecimal.TEN, AccountStatus.ACTIVE);

        assertThatThrownBy(() -> accountService.create(request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.CLIENT_INACTIVE);
        verify(accountRepository, never()).saveAndFlush(any());
    }

    @Test
    void shouldReturnAccountByNumber() {
        when(accountRepository.findByAccountNumber(ACCOUNT_NUMBER)).thenReturn(Optional.of(account(AccountStatus.ACTIVE)));

        assertThat(accountService.findByAccountNumber(ACCOUNT_NUMBER).accountType()).isEqualTo(AccountType.SAVINGS);
    }

    @Test
    void shouldThrowNotFoundWhenAccountDoesNotExist() {
        when(accountRepository.findByAccountNumber(ACCOUNT_NUMBER)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.findByAccountNumber(ACCOUNT_NUMBER))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
    }

    @Test
    void shouldFilterAccountsByClientWhenProvided() {
        PageRequest pageable = PageRequest.of(0, 20);

        when(accountRepository.findByClientId(CLIENT_ID, pageable))
                .thenReturn(new PageImpl<>(List.of(account(AccountStatus.ACTIVE)), pageable, 1));

        PageResponse<AccountResponse> page = accountService.findAll(CLIENT_ID, pageable);

        assertThat(page.content()).hasSize(1);
        verify(accountRepository, never()).findAll(pageable);
    }

    @Test
    void shouldListAllAccountsWhenClientIsBlank() {
        PageRequest pageable = PageRequest.of(0, 20);

        when(accountRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(), pageable, 0));

        assertThat(accountService.findAll(" ", pageable).totalElements()).isZero();
    }

    @Test
    void shouldDeactivateAccountWithoutCheckingClient() {
        Account account = account(AccountStatus.ACTIVE);
        when(accountRepository.findByAccountNumber(ACCOUNT_NUMBER)).thenReturn(Optional.of(account));
        when(accountRepository.saveAndFlush(account)).thenReturn(account);

        AccountResponse response = accountService.patch(ACCOUNT_NUMBER, new AccountPatchRequest(AccountStatus.INACTIVE));

        assertThat(response.status()).isEqualTo(AccountStatus.INACTIVE);
        verifyNoInteractions(clientRepository);
    }

    @Test
    void shouldNotActivateAccountOfInactiveClient() {
        when(accountRepository.findByAccountNumber(ACCOUNT_NUMBER)).thenReturn(Optional.of(account(AccountStatus.INACTIVE)));
        when(clientRepository.findByClientId(CLIENT_ID)).thenReturn(Optional.of(client(ClientStatus.INACTIVE)));

        AccountPatchRequest request = new AccountPatchRequest(AccountStatus.ACTIVE);

        assertThatThrownBy(() -> accountService.patch(ACCOUNT_NUMBER, request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.CLIENT_INACTIVE);
    }

    @Test
    void shouldActivateAccountOfActiveClient() {
        Account account = account(AccountStatus.INACTIVE);

        when(accountRepository.findByAccountNumber(ACCOUNT_NUMBER)).thenReturn(Optional.of(account));
        when(clientRepository.findByClientId(CLIENT_ID)).thenReturn(Optional.of(client(ClientStatus.ACTIVE)));
        when(accountRepository.saveAndFlush(account)).thenReturn(account);
        assertThat(accountService.patch(ACCOUNT_NUMBER, new AccountPatchRequest(AccountStatus.ACTIVE)).status())
                .isEqualTo(AccountStatus.ACTIVE);
    }

    private Client client(ClientStatus status) {
        Client client = new Client();

        client.setClientId(CLIENT_ID);
        client.setName("Jose Lema");
        client.setStatus(status);
        return client;
    }

    private Account account(AccountStatus status) {
        Account account = new Account();

        account.setAccountNumber(ACCOUNT_NUMBER);
        account.setAccountType(AccountType.SAVINGS);
        account.setInitialBalance(new BigDecimal("2000.00"));
        account.setAvailableBalance(new BigDecimal("2000.00"));
        account.setStatus(status);
        account.setClientId(CLIENT_ID);
        return account;
    }
}
