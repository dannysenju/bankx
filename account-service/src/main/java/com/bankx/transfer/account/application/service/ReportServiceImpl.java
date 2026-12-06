package com.bankx.transfer.account.application.service;

import com.bankx.transfer.account.application.dto.request.AccountStatementRequest;
import com.bankx.transfer.account.application.dto.response.AccountStatementResponse;
import com.bankx.transfer.account.application.dto.response.AccountStatementResponse.AccountSummary;
import com.bankx.transfer.account.application.dto.response.AccountStatementResponse.MovementLine;
import com.bankx.transfer.account.application.mapper.AccountMapper;
import com.bankx.transfer.account.application.mapper.MovementMapper;
import com.bankx.transfer.account.domain.entity.Account;
import com.bankx.transfer.account.domain.entity.Client;
import com.bankx.transfer.account.domain.entity.Movement;
import com.bankx.transfer.account.domain.exception.BusinessException;
import com.bankx.transfer.account.domain.exception.ErrorCode;
import com.bankx.transfer.account.domain.repository.AccountRepository;
import com.bankx.transfer.account.domain.repository.ClientRepository;
import com.bankx.transfer.account.domain.repository.MovementRepository;
import com.bankx.transfer.account.infrastructure.config.ReportProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Default implementation of {@link ReportService}. Movements are loaded with a single query for all the
 * accounts of the client and grouped in memory, so a P2P between two accounts of the same client appears
 * as a debit in one and a credit in the other.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(AccountMapper.MONEY_SCALE, RoundingMode.HALF_DOWN);

    private final ClientRepository clientRepository;
    private final AccountRepository accountRepository;
    private final MovementRepository movementRepository;
    private final ReportProperties properties;
    private final Clock clock;

    /**
     * {@inheritDoc}
     */
    @Override
    public AccountStatementResponse accountStatement(AccountStatementRequest request) {
        validateRange(request.startDate(), request.endDate());

        Client client = clientRepository.findByClientId(request.clientId())
                .orElseThrow(() -> new BusinessException(ErrorCode.CLIENT_NOT_FOUND));
        List<Account> accounts = accountRepository.findAllByClientIdOrderByIdAsc(client.getClientId());
        List<Movement> movements = accounts.isEmpty() ? List.of()
                : movementRepository.findForStatement(accounts.stream().map(Account::getId).toList(),
                toUtc(request.startDate()), toUtc(request.endDate().plusDays(1)));
        List<AccountSummary> summaries = accounts.stream()
                .map(account -> summarize(account, movements))
                .toList();

        return new AccountStatementResponse(client.getClientId(), client.getName(), request.startDate(),
                request.endDate(), properties.timeZone().getId(), LocalDateTime.now(clock.withZone(properties.timeZone())),
                summaries);
    }

    private void validateRange(LocalDate start, LocalDate end) {
        if (start.isAfter(end)) {
            throw new BusinessException(ErrorCode.DATE_RANGE_INVERTED);
        }

        if (ChronoUnit.DAYS.between(start, end) + 1 > properties.maxDays()) {
            throw new BusinessException(ErrorCode.DATE_RANGE_TOO_LONG);
        }
    }

    private AccountSummary summarize(Account account, List<Movement> movements) {
        String number = account.getAccountNumber();
        List<MovementLine> lines = movements.stream()
                .filter(movement -> number.equals(accountNumberOf(movement.getFromAccount()))
                        || number.equals(accountNumberOf(movement.getToAccount())))
                .map(movement -> toLine(movement, number))
                .toList();
        BigDecimal credits = lines.stream().map(MovementLine::amount)
                .filter(amount -> amount.signum() > 0)
                .reduce(ZERO, BigDecimal::add);
        BigDecimal debits = lines.stream().map(MovementLine::amount)
                .filter(amount -> amount.signum() < 0)
                .reduce(ZERO, BigDecimal::add);

        return new AccountSummary(number, account.getAccountType(), account.getStatus(), account.getInitialBalance(),
                account.getAvailableBalance(), credits, debits, lines);
    }

    private MovementLine toLine(Movement movement, String accountNumber) {
        boolean credit = accountNumber.equals(accountNumberOf(movement.getToAccount()));
        String counterparty = credit
                ? accountNumberOf(movement.getFromAccount())
                : accountNumberOf(movement.getToAccount());

        return new MovementLine(
                movement.getId(),
                toZone(movement.getCreatedAt()),
                movement.getMovementType(),
                MovementMapper.signedAmount(movement, accountNumber),
                credit ? movement.getToBalanceAfter() : movement.getFromBalanceAfter(),
                counterparty,
                movement.getExternalBankCode(),
                movement.getExternalAccountNumber(),
                movement.getDescription());
    }

    private LocalDateTime toUtc(LocalDate date) {
        return date.atStartOfDay(properties.timeZone()).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
    }

    private LocalDateTime toZone(LocalDateTime utc) {
        return utc == null ? null : utc.atOffset(ZoneOffset.UTC).atZoneSameInstant(properties.timeZone()).toLocalDateTime();
    }

    private String accountNumberOf(Account account) {
        return account == null ? null : account.getAccountNumber();
    }
}
