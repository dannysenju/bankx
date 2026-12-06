package com.bankx.transfer.account.application.service;

import com.bankx.transfer.account.application.dto.request.AccountStatementRequest;
import com.bankx.transfer.account.application.dto.response.AccountStatementResponse;
import com.bankx.transfer.account.application.dto.response.AccountStatementResponse.AccountSummary;
import com.bankx.transfer.account.application.dto.response.AccountStatementResponse.MovementLine;
import com.bankx.transfer.account.domain.entity.Account;
import com.bankx.transfer.account.domain.entity.Client;
import com.bankx.transfer.account.domain.entity.Movement;
import com.bankx.transfer.account.domain.enums.AccountStatus;
import com.bankx.transfer.account.domain.enums.AccountType;
import com.bankx.transfer.account.domain.enums.ClientStatus;
import com.bankx.transfer.account.domain.enums.MovementType;
import com.bankx.transfer.account.domain.exception.BusinessException;
import com.bankx.transfer.account.domain.exception.ErrorCode;
import com.bankx.transfer.account.domain.repository.AccountRepository;
import com.bankx.transfer.account.domain.repository.ClientRepository;
import com.bankx.transfer.account.domain.repository.MovementRepository;
import com.bankx.transfer.account.infrastructure.config.ReportProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceImplTest {

    private static final String CLIENT_ID = "1045789632";
    private static final String CHECKING = "5700000001";
    private static final String SAVINGS = "8900000003";
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2022-02-11T12:00:00Z"), ZoneOffset.UTC);

    @Mock
    private ClientRepository clientRepository;
    @Mock
    private AccountRepository accountRepository;
    @Mock
    private MovementRepository movementRepository;

    private ReportServiceImpl service(ZoneId zone, int maxDays) {
        return new ReportServiceImpl(clientRepository, accountRepository, movementRepository,
                new ReportProperties(zone, maxDays), CLOCK);
    }

    @Test
    void shouldBuildStatementWithSignedMovementsAndTotalsPerAccount() {
        Account checking = account(2L, CHECKING, AccountType.CHECKING, "100.00", "700.00");
        Account savings = account(4L, SAVINGS, AccountType.SAVINGS, "540.00", "0.00");
        when(clientRepository.findByClientId(CLIENT_ID)).thenReturn(Optional.of(client()));
        when(accountRepository.findAllByClientIdOrderByIdAsc(CLIENT_ID)).thenReturn(List.of(checking, savings));
        Movement deposit = movement(10L, MovementType.DEPOSIT, "600.00", null, checking, "2022-02-10T09:00:00");
        deposit.setToBalanceAfter(new BigDecimal("700.00"));
        Movement withdrawal = movement(11L, MovementType.WITHDRAWAL, "540.00", savings, null, "2022-02-08T15:30:00");
        withdrawal.setFromBalanceAfter(new BigDecimal("0.00"));
        when(movementRepository.findForStatement(List.of(2L, 4L),
                LocalDateTime.parse("2022-02-01T00:00:00"), LocalDateTime.parse("2022-02-11T00:00:00")))
                .thenReturn(List.of(withdrawal, deposit));

        AccountStatementResponse statement = service(ZoneOffset.UTC, 366).accountStatement(
                new AccountStatementRequest(CLIENT_ID, LocalDate.of(2022, 2, 1), LocalDate.of(2022, 2, 10)));

        assertThat(statement.clientName()).isEqualTo("Marianela Montalvo");
        assertThat(statement.accounts()).extracting(AccountSummary::accountNumber).containsExactly(CHECKING, SAVINGS);
        AccountSummary checkingSummary = statement.accounts().get(0);
        assertThat(checkingSummary.initialBalance()).isEqualByComparingTo("100.00");
        assertThat(checkingSummary.availableBalance()).isEqualByComparingTo("700.00");
        assertThat(checkingSummary.totalCredits()).isEqualByComparingTo("600.00");
        assertThat(checkingSummary.totalDebits()).isEqualByComparingTo("0");
        MovementLine credit = checkingSummary.movements().getFirst();
        assertThat(credit.amount()).isEqualByComparingTo("600.00");
        assertThat(credit.balanceAfter()).isEqualByComparingTo("700.00");
        AccountSummary savingsSummary = statement.accounts().get(1);
        assertThat(savingsSummary.movements().getFirst().amount()).isEqualByComparingTo("-540.00");
        assertThat(savingsSummary.movements().getFirst().balanceAfter()).isEqualByComparingTo("0.00");
        assertThat(savingsSummary.totalDebits()).isEqualByComparingTo("-540.00");
    }

    @Test
    void shouldShowTransferBetweenOwnAccountsAsDebitAndCredit() {
        Account checking = account(2L, CHECKING, AccountType.CHECKING, "100.00", "650.00");
        Account savings = account(4L, SAVINGS, AccountType.SAVINGS, "540.00", "590.00");
        when(clientRepository.findByClientId(CLIENT_ID)).thenReturn(Optional.of(client()));
        when(accountRepository.findAllByClientIdOrderByIdAsc(CLIENT_ID)).thenReturn(List.of(checking, savings));
        Movement transfer = movement(12L, MovementType.P2P, "50.00", checking, savings, "2022-02-09T10:00:00");
        transfer.setFromBalanceAfter(new BigDecimal("650.00"));
        transfer.setToBalanceAfter(new BigDecimal("590.00"));
        when(movementRepository.findForStatement(any(), any(), any())).thenReturn(List.of(transfer));

        AccountStatementResponse statement = service(ZoneOffset.UTC, 366).accountStatement(
                new AccountStatementRequest(CLIENT_ID, LocalDate.of(2022, 2, 1), LocalDate.of(2022, 2, 10)));

        MovementLine debit = statement.accounts().get(0).movements().getFirst();
        MovementLine credit = statement.accounts().get(1).movements().getFirst();
        assertThat(debit.amount()).isEqualByComparingTo("-50.00");
        assertThat(debit.balanceAfter()).isEqualByComparingTo("650.00");
        assertThat(debit.counterpartyAccountNumber()).isEqualTo(SAVINGS);
        assertThat(credit.amount()).isEqualByComparingTo("50.00");
        assertThat(credit.balanceAfter()).isEqualByComparingTo("590.00");
        assertThat(credit.counterpartyAccountNumber()).isEqualTo(CHECKING);
    }

    @Test
    void shouldEvaluateDaysInConfiguredTimeZone() {
        ZoneId guayaquil = ZoneId.of("America/Guayaquil");
        Account checking = account(2L, CHECKING, AccountType.CHECKING, "100.00", "700.00");
        when(clientRepository.findByClientId(CLIENT_ID)).thenReturn(Optional.of(client()));
        when(accountRepository.findAllByClientIdOrderByIdAsc(CLIENT_ID)).thenReturn(List.of(checking));
        Movement deposit = movement(10L, MovementType.DEPOSIT, "600.00", null, checking, "2022-02-11T03:00:00");
        when(movementRepository.findForStatement(List.of(2L),
                LocalDateTime.parse("2022-02-10T05:00:00"), LocalDateTime.parse("2022-02-11T05:00:00")))
                .thenReturn(List.of(deposit));

        AccountStatementResponse statement = service(guayaquil, 366).accountStatement(
                new AccountStatementRequest(CLIENT_ID, LocalDate.of(2022, 2, 10), LocalDate.of(2022, 2, 10)));

        assertThat(statement.timeZone()).isEqualTo("America/Guayaquil");
        assertThat(statement.accounts().getFirst().movements().getFirst().date())
                .isEqualTo(LocalDateTime.parse("2022-02-10T22:00:00"));
    }

    @Test
    void shouldReturnAccountsWithoutQueryingMovementsWhenClientHasNoAccounts() {
        when(clientRepository.findByClientId(CLIENT_ID)).thenReturn(Optional.of(client()));
        when(accountRepository.findAllByClientIdOrderByIdAsc(CLIENT_ID)).thenReturn(List.of());

        AccountStatementResponse statement = service(ZoneOffset.UTC, 366).accountStatement(
                new AccountStatementRequest(CLIENT_ID, LocalDate.of(2022, 2, 1), LocalDate.of(2022, 2, 10)));

        assertThat(statement.accounts()).isEmpty();
        verifyNoInteractions(movementRepository);
    }

    @Test
    void shouldRejectUnknownClient() {
        when(clientRepository.findByClientId(CLIENT_ID)).thenReturn(Optional.empty());

        AccountStatementRequest request = new AccountStatementRequest(CLIENT_ID, LocalDate.of(2022, 2, 1), LocalDate.of(2022, 2, 10));
        ReportServiceImpl reportService = service(ZoneOffset.UTC, 366);

        assertThatThrownBy(() -> reportService.accountStatement(request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.CLIENT_NOT_FOUND);
    }

    @Test
    void shouldRejectInvertedRange() {
        assertThatThrownBy(() -> service(ZoneOffset.UTC, 366).accountStatement(
                new AccountStatementRequest(CLIENT_ID, LocalDate.of(2022, 2, 10), LocalDate.of(2022, 2, 1))))
                .extracting("errorCode").isEqualTo(ErrorCode.DATE_RANGE_INVERTED);
        verifyNoInteractions(clientRepository);
    }

    @Test
    void shouldRejectRangeLongerThanMaximum() {
        assertThatThrownBy(() -> service(ZoneOffset.UTC, 10).accountStatement(
                new AccountStatementRequest(CLIENT_ID, LocalDate.of(2022, 2, 1), LocalDate.of(2022, 2, 11))))
                .extracting("errorCode").isEqualTo(ErrorCode.DATE_RANGE_TOO_LONG);
    }

    @Test
    void shouldAcceptRangeEqualToMaximum() {
        when(clientRepository.findByClientId(CLIENT_ID)).thenReturn(Optional.of(client()));
        when(accountRepository.findAllByClientIdOrderByIdAsc(CLIENT_ID)).thenReturn(List.of());

        service(ZoneOffset.UTC, 10).accountStatement(
                new AccountStatementRequest(CLIENT_ID, LocalDate.of(2022, 2, 1), LocalDate.of(2022, 2, 10)));

        verify(clientRepository).findByClientId(CLIENT_ID);
    }

    private Client client() {
        Client client = new Client();
        client.setClientId(CLIENT_ID);
        client.setName("Marianela Montalvo");
        client.setStatus(ClientStatus.ACTIVE);
        return client;
    }

    private Account account(Long id, String number, AccountType type, String initial, String available) {
        Account account = new Account();
        account.setId(id);
        account.setAccountNumber(number);
        account.setAccountType(type);
        account.setInitialBalance(new BigDecimal(initial));
        account.setAvailableBalance(new BigDecimal(available));
        account.setStatus(AccountStatus.ACTIVE);
        account.setClientId(CLIENT_ID);
        return account;
    }

    private Movement movement(Long id, MovementType type, String amount, Account from, Account to, String createdAt) {
        Movement movement = new Movement();
        movement.setId(id);
        movement.setMovementType(type);
        movement.setAmount(new BigDecimal(amount));
        movement.setFromAccount(from);
        movement.setToAccount(to);
        movement.setCreatedAt(LocalDateTime.parse(createdAt));
        return movement;
    }
}
