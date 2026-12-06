package com.bankx.transfer.account.application.service;

import com.bankx.transfer.account.application.dto.request.MovementCreateRequest;
import com.bankx.transfer.account.application.dto.request.MovementPatchRequest;
import com.bankx.transfer.account.application.dto.response.MovementCreationResult;
import com.bankx.transfer.account.application.dto.response.MovementResponse;
import com.bankx.transfer.account.domain.entity.Account;
import com.bankx.transfer.account.domain.entity.Movement;
import com.bankx.transfer.account.domain.enums.AccountStatus;
import com.bankx.transfer.account.domain.enums.MovementType;
import com.bankx.transfer.account.domain.exception.BusinessException;
import com.bankx.transfer.account.domain.exception.ErrorCode;
import com.bankx.transfer.account.domain.repository.AccountRepository;
import com.bankx.transfer.account.domain.repository.MovementRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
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
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MovementServiceImplTest {

    private static final String SAVINGS = "8900000001";
    private static final String CHECKING = "5700000001";

    @Mock
    private MovementRepository movementRepository;
    @Mock
    private AccountRepository accountRepository;
    @InjectMocks
    private MovementServiceImpl movementService;

    @Test
    void shouldDebitWithdrawalAndStoreBalanceAfter() {
        Account account = account(1L, SAVINGS, "2000.00", AccountStatus.ACTIVE);
        stubLockedAccount(account);
        stubSave();

        MovementCreationResult result = movementService.create(request(SAVINGS, MovementType.WITHDRAWAL, "-575"), null);

        assertThat(account.getAvailableBalance()).isEqualByComparingTo("1425.00");
        MovementResponse movement = result.movement();
        assertThat(result.replayed()).isFalse();
        assertThat(movement.amount()).isEqualByComparingTo("575.00");
        assertThat(movement.signedAmount()).isEqualByComparingTo("-575.00");
        assertThat(movement.fromAccountNumber()).isEqualTo(SAVINGS);
        assertThat(movement.toAccountNumber()).isNull();
        assertThat(movement.fromBalanceAfter()).isEqualByComparingTo("1425.00");
    }

    @Test
    void shouldCreditDeposit() {
        Account account = account(2L, CHECKING, "100.00", AccountStatus.ACTIVE);
        stubLockedAccount(account);
        stubSave();

        MovementResponse movement = movementService.create(request(CHECKING, MovementType.DEPOSIT, "600"), null)
                .movement();

        assertThat(account.getAvailableBalance()).isEqualByComparingTo("700.00");
        assertThat(movement.toAccountNumber()).isEqualTo(CHECKING);
        assertThat(movement.toBalanceAfter()).isEqualByComparingTo("700.00");
        assertThat(movement.signedAmount()).isEqualByComparingTo("600.00");
    }

    @Test
    void shouldAllowDebitThatLeavesBalanceAtZero() {
        Account account = account(4L, SAVINGS, "540.00", AccountStatus.ACTIVE);
        stubLockedAccount(account);
        stubSave();

        movementService.create(request(SAVINGS, MovementType.WITHDRAWAL, "-540"), null);

        assertThat(account.getAvailableBalance()).isEqualByComparingTo("0.00");
    }

    @Test
    void shouldRejectDebitWhenBalanceIsNotEnough() {
        Account account = account(3L, SAVINGS, "0.00", AccountStatus.ACTIVE);
        stubLockedAccount(account);

        assertThatThrownBy(() -> movementService.create(request(SAVINGS, MovementType.PURCHASE, "-0.01"), null))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.INSUFFICIENT_BALANCE);
        assertThat(account.getAvailableBalance()).isEqualByComparingTo("0.00");
        verify(movementRepository, never()).saveAndFlush(any());
    }

    @Test
    void shouldMoveMoneyBetweenAccountsLockingInAscendingIdOrder() {
        Account source = account(7L, SAVINGS, "1000.00", AccountStatus.ACTIVE);
        Account target = account(3L, CHECKING, "100.00", AccountStatus.ACTIVE);
        stubLockedAccount(source);
        stubLockedAccount(target);
        stubSave();
        MovementCreateRequest request = new MovementCreateRequest(SAVINGS, MovementType.P2P, new BigDecimal("-50"),
                CHECKING, null, null, null);

        MovementResponse movement = movementService.create(request, null).movement();

        InOrder order = inOrder(accountRepository);
        order.verify(accountRepository).findByIdForUpdate(3L);
        order.verify(accountRepository).findByIdForUpdate(7L);
        assertThat(source.getAvailableBalance()).isEqualByComparingTo("950.00");
        assertThat(target.getAvailableBalance()).isEqualByComparingTo("150.00");
        assertThat(movement.fromBalanceAfter()).isEqualByComparingTo("950.00");
        assertThat(movement.toBalanceAfter()).isEqualByComparingTo("150.00");
        assertThat(movement.signedAmount()).isEqualByComparingTo("-50.00");
    }

    @Test
    void shouldNotCreditCounterpartyWhenSourceHasNoBalance() {
        Account source = account(1L, SAVINGS, "10.00", AccountStatus.ACTIVE);
        Account target = account(2L, CHECKING, "100.00", AccountStatus.ACTIVE);
        stubLockedAccount(source);
        stubLockedAccount(target);
        MovementCreateRequest request = new MovementCreateRequest(SAVINGS, MovementType.P2P, new BigDecimal("-50"),
                CHECKING, null, null, null);

        assertThatThrownBy(() -> movementService.create(request, null))
                .extracting("errorCode").isEqualTo(ErrorCode.INSUFFICIENT_BALANCE);
        assertThat(target.getAvailableBalance()).isEqualByComparingTo("100.00");
    }

    @Test
    void shouldCreditIncomingExternalTransferAndKeepBankData() {
        Account account = account(1L, SAVINGS, "0.00", AccountStatus.ACTIVE);
        stubLockedAccount(account);
        stubSave();
        MovementCreateRequest request = new MovementCreateRequest(SAVINGS, MovementType.EXTERNAL_TRANSFER,
                new BigDecimal("80"), null, "BANKY", "ES9121000418", "From other bank");

        MovementResponse movement = movementService.create(request, null).movement();

        assertThat(account.getAvailableBalance()).isEqualByComparingTo("80.00");
        assertThat(movement.toAccountNumber()).isEqualTo(SAVINGS);
        assertThat(movement.fromAccountNumber()).isNull();
        assertThat(movement.externalBankCode()).isEqualTo("BANKY");
    }

    @Test
    void shouldDebitOutgoingExternalTransfer() {
        Account account = account(1L, SAVINGS, "100.00", AccountStatus.ACTIVE);
        stubLockedAccount(account);
        stubSave();
        MovementCreateRequest request = new MovementCreateRequest(SAVINGS, MovementType.EXTERNAL_TRANSFER,
                new BigDecimal("-30"), null, "BANKY", "ES9121000418", null);

        MovementResponse movement = movementService.create(request, null).movement();

        assertThat(account.getAvailableBalance()).isEqualByComparingTo("70.00");
        assertThat(movement.fromAccountNumber()).isEqualTo(SAVINGS);
    }

    @Test
    void shouldRejectMovementOnInactiveAccount() {
        stubLockedAccount(account(1L, SAVINGS, "100.00", AccountStatus.INACTIVE));

        assertThatThrownBy(() -> movementService.create(request(SAVINGS, MovementType.DEPOSIT, "10"), null))
                .extracting("errorCode").isEqualTo(ErrorCode.ACCOUNT_INACTIVE);
    }

    @Test
    void shouldRejectMovementOnUnknownAccount() {
        when(accountRepository.findIdByAccountNumber(SAVINGS)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> movementService.create(request(SAVINGS, MovementType.DEPOSIT, "10"), null))
                .extracting("errorCode").isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
    }

    @Test
    void shouldValidateRulesBeforeTouchingAccounts() {
        assertThatThrownBy(() -> movementService.create(request(SAVINGS, MovementType.DEPOSIT, "-10"), null))
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_AMOUNT);
        verifyNoInteractions(accountRepository);
    }

    @Test
    void shouldStoreIdempotencyKeyAndRequestHash() {
        stubLockedAccount(account(1L, SAVINGS, "100.00", AccountStatus.ACTIVE));
        stubSave();
        MovementCreateRequest request = request(SAVINGS, MovementType.DEPOSIT, "10");
        when(movementRepository.findWithAccountsByIdempotencyKey("key-1")).thenReturn(Optional.empty());

        movementService.create(request, "key-1");

        ArgumentCaptor<Movement> captor = ArgumentCaptor.forClass(Movement.class);
        verify(movementRepository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getIdempotencyKey()).isEqualTo("key-1");
        assertThat(captor.getValue().getRequestHash()).isEqualTo(RequestFingerprint.of(request));
    }

    @Test
    void shouldReturnOriginalMovementWhenKeyIsRepeatedWithSameRequest() {
        MovementCreateRequest request = request(SAVINGS, MovementType.WITHDRAWAL, "-575");
        Movement existing = movement(MovementType.WITHDRAWAL, "575.00");
        existing.setFromAccount(account(1L, SAVINGS, "1425.00", AccountStatus.ACTIVE));
        existing.setRequestHash(RequestFingerprint.of(request));
        when(movementRepository.findWithAccountsByIdempotencyKey("key-1")).thenReturn(Optional.of(existing));

        MovementCreationResult result = movementService.create(request, "key-1");

        assertThat(result.replayed()).isTrue();
        assertThat(result.movement().signedAmount()).isEqualByComparingTo("-575.00");
        verifyNoInteractions(accountRepository);
        verify(movementRepository, never()).saveAndFlush(any());
    }

    @Test
    void shouldRejectRepeatedKeyWithDifferentRequest() {
        Movement existing = movement(MovementType.WITHDRAWAL, "575.00");
        existing.setRequestHash(RequestFingerprint.of(request(SAVINGS, MovementType.WITHDRAWAL, "-575")));
        when(movementRepository.findWithAccountsByIdempotencyKey("key-1")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> movementService.create(request(SAVINGS, MovementType.WITHDRAWAL, "-100"), "key-1"))
                .extracting("errorCode").isEqualTo(ErrorCode.IDEMPOTENCY_KEY_REUSED);
        verifyNoInteractions(accountRepository);
    }

    @Test
    void shouldReturnMovementWithAccountNumbers() {
        Movement movement = movement(MovementType.DEPOSIT, "600.00");
        movement.setToAccount(account(2L, CHECKING, "700.00", AccountStatus.ACTIVE));
        when(movementRepository.findWithAccountsById(1L)).thenReturn(Optional.of(movement));

        MovementResponse response = movementService.findById(1L);

        assertThat(response.toAccountNumber()).isEqualTo(CHECKING);
        assertThat(response.amount()).isEqualByComparingTo("600.00");
    }

    @Test
    void shouldThrowNotFoundWhenMovementDoesNotExist() {
        when(movementRepository.findWithAccountsById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> movementService.findById(9L))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.MOVEMENT_NOT_FOUND);
    }

    @Test
    void shouldSignListedMovementsFromFilteredAccountPerspective() {
        PageRequest pageable = PageRequest.of(0, 20);
        Movement transfer = movement(MovementType.P2P, "50.00");
        transfer.setFromAccount(account(1L, SAVINGS, "950.00", AccountStatus.ACTIVE));
        transfer.setToAccount(account(2L, CHECKING, "150.00", AccountStatus.ACTIVE));
        when(movementRepository.findByAccountNumber(CHECKING, pageable))
                .thenReturn(new PageImpl<>(List.of(transfer), pageable, 1));

        MovementResponse response = movementService.findAll(CHECKING, pageable).content().getFirst();

        assertThat(response.signedAmount()).isEqualByComparingTo("50.00");
        verify(movementRepository, never()).findAll(pageable);
    }

    @Test
    void shouldListAllMovementsWhenAccountIsMissing() {
        PageRequest pageable = PageRequest.of(0, 20);
        when(movementRepository.findAll(pageable))
                .thenReturn(new PageImpl<>(List.of(movement(MovementType.DEPOSIT, "1.00")), pageable, 1));

        assertThat(movementService.findAll(null, pageable).totalElements()).isEqualTo(1);
    }

    @Test
    void shouldChangeOnlyDescription() {
        Movement movement = movement(MovementType.DEPOSIT, "600.00");
        when(movementRepository.findWithAccountsById(1L)).thenReturn(Optional.of(movement));
        when(movementRepository.saveAndFlush(movement)).thenReturn(movement);

        MovementResponse response = movementService.patch(1L, new MovementPatchRequest("Salary"));

        assertThat(response.description()).isEqualTo("Salary");
        assertThat(response.amount()).isEqualByComparingTo("600.00");
        assertThat(response.movementType()).isEqualTo(MovementType.DEPOSIT);
    }

    private void stubLockedAccount(Account account) {
        when(accountRepository.findIdByAccountNumber(account.getAccountNumber())).thenReturn(Optional.of(account.getId()));
        when(accountRepository.findByIdForUpdate(account.getId())).thenReturn(Optional.of(account));
    }

    private void stubSave() {
        when(movementRepository.saveAndFlush(any(Movement.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private MovementCreateRequest request(String accountNumber, MovementType type, String amount) {
        return new MovementCreateRequest(accountNumber, type, new BigDecimal(amount), null, null, null, null);
    }

    private Movement movement(MovementType type, String amount) {
        Movement movement = new Movement();
        movement.setId(1L);
        movement.setMovementType(type);
        movement.setAmount(new BigDecimal(amount));
        return movement;
    }

    private Account account(Long id, String number, String balance, AccountStatus status) {
        Account account = new Account();
        account.setId(id);
        account.setAccountNumber(number);
        account.setAvailableBalance(new BigDecimal(balance));
        account.setStatus(status);
        return account;
    }
}
