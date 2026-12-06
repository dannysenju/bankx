package com.bankx.transfer.account.application.service;

import com.bankx.transfer.account.application.dto.request.MovementCreateRequest;
import com.bankx.transfer.account.application.dto.request.MovementPatchRequest;
import com.bankx.transfer.account.application.dto.response.MovementCreationResult;
import com.bankx.transfer.account.application.dto.response.MovementResponse;
import com.bankx.transfer.account.application.dto.response.PageResponse;
import com.bankx.transfer.account.application.mapper.AccountMapper;
import com.bankx.transfer.account.application.mapper.MovementMapper;
import com.bankx.transfer.account.domain.entity.Account;
import com.bankx.transfer.account.domain.entity.Movement;
import com.bankx.transfer.account.domain.enums.AccountStatus;
import com.bankx.transfer.account.domain.enums.MovementType;
import com.bankx.transfer.account.domain.exception.BusinessException;
import com.bankx.transfer.account.domain.exception.ErrorCode;
import com.bankx.transfer.account.domain.repository.AccountRepository;
import com.bankx.transfer.account.domain.repository.MovementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

/**
 * Default implementation of {@link MovementService}.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MovementServiceImpl implements MovementService {

    private final MovementRepository movementRepository;
    private final AccountRepository accountRepository;

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public MovementCreationResult create(MovementCreateRequest request, String idempotencyKey) {
        String fingerprint = RequestFingerprint.of(request);
        Optional<MovementCreationResult> replay = findReplay(idempotencyKey, fingerprint, request.accountNumber());
        if (replay.isPresent()) {
            return replay.get();
        }
        MovementRequestValidator.validate(request);

        Long accountId = getAccountId(request.accountNumber());
        Long counterpartyId = request.movementType() == MovementType.P2P
                ? getAccountId(request.counterpartyAccountNumber())
                : null;
        Account account;
        Account counterparty = null;
        if (counterpartyId == null) {
            account = lockActive(accountId);
        } else if (accountId < counterpartyId) {
            account = lockActive(accountId);
            counterparty = lockActive(counterpartyId);
        } else {
            counterparty = lockActive(counterpartyId);
            account = lockActive(accountId);
        }

        Movement movement = buildMovement(request, idempotencyKey, fingerprint);
        BigDecimal amount = movement.getAmount();
        if (request.amount().signum() > 0) {
            credit(account, amount);
            movement.setToAccount(account);
            movement.setToBalanceAfter(account.getAvailableBalance());
        } else {
            debit(account, amount);
            movement.setFromAccount(account);
            movement.setFromBalanceAfter(account.getAvailableBalance());
        }
        if (counterparty != null) {
            credit(counterparty, amount);
            movement.setToAccount(counterparty);
            movement.setToBalanceAfter(counterparty.getAvailableBalance());
        }
        Movement saved = movementRepository.saveAndFlush(movement);
        return new MovementCreationResult(MovementMapper.toResponse(saved, request.accountNumber()), false);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public MovementResponse findById(Long id) {
        return MovementMapper.toResponse(getMovement(id));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PageResponse<MovementResponse> findAll(String accountNumber, Pageable pageable) {
        boolean filtered = accountNumber != null && !accountNumber.isBlank();
        Page<Movement> page = filtered
                ? movementRepository.findByAccountNumber(accountNumber, pageable)
                : movementRepository.findAll(pageable);
        String perspective = filtered ? accountNumber : null;
        return PageResponse.from(page.map(movement -> MovementMapper.toResponse(movement, perspective)));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public MovementResponse patch(Long id, MovementPatchRequest request) {
        Movement movement = getMovement(id);
        movement.setDescription(request.description());
        return MovementMapper.toResponse(movementRepository.saveAndFlush(movement));
    }

    private Optional<MovementCreationResult> findReplay(String idempotencyKey, String fingerprint,
                                                        String accountNumber) {
        if (idempotencyKey == null) {
            return Optional.empty();
        }
        return movementRepository.findWithAccountsByIdempotencyKey(idempotencyKey).map(existing -> {
            if (!fingerprint.equals(existing.getRequestHash())) {
                throw new BusinessException(ErrorCode.IDEMPOTENCY_KEY_REUSED);
            }
            return new MovementCreationResult(MovementMapper.toResponse(existing, accountNumber), true);
        });
    }

    private Movement buildMovement(MovementCreateRequest request, String idempotencyKey, String fingerprint) {
        Movement movement = new Movement();
        movement.setMovementType(request.movementType());
        movement.setAmount(request.amount().abs().setScale(AccountMapper.MONEY_SCALE, RoundingMode.UNNECESSARY));
        movement.setExternalBankCode(request.externalBankCode());
        movement.setExternalAccountNumber(request.externalAccountNumber());
        movement.setDescription(request.description());
        movement.setIdempotencyKey(idempotencyKey);
        movement.setRequestHash(fingerprint);
        return movement;
    }

    private void credit(Account account, BigDecimal amount) {
        account.setAvailableBalance(account.getAvailableBalance().add(amount));
    }

    private void debit(Account account, BigDecimal amount) {
        if (account.getAvailableBalance().compareTo(amount) < 0) {
            throw new BusinessException(ErrorCode.INSUFFICIENT_BALANCE);
        }
        account.setAvailableBalance(account.getAvailableBalance().subtract(amount));
    }

    private Long getAccountId(String accountNumber) {
        return accountRepository.findIdByAccountNumber(accountNumber)
                .orElseThrow(() -> new BusinessException(ErrorCode.ACCOUNT_NOT_FOUND));
    }

    private Account lockActive(Long accountId) {
        Account account = accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ACCOUNT_NOT_FOUND));
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.ACCOUNT_INACTIVE);
        }
        return account;
    }

    private Movement getMovement(Long id) {
        return movementRepository.findWithAccountsById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.MOVEMENT_NOT_FOUND));
    }
}
