package com.bankx.transfer.account.application.service;

import com.bankx.transfer.account.application.dto.request.MovementPatchRequest;
import com.bankx.transfer.account.application.dto.response.MovementResponse;
import com.bankx.transfer.account.domain.entity.Account;
import com.bankx.transfer.account.domain.entity.Movement;
import com.bankx.transfer.account.domain.enums.MovementType;
import com.bankx.transfer.account.domain.exception.BusinessException;
import com.bankx.transfer.account.domain.exception.ErrorCode;
import com.bankx.transfer.account.domain.repository.MovementRepository;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MovementServiceImplTest {

    @Mock
    private MovementRepository movementRepository;
    @InjectMocks
    private MovementServiceImpl movementService;

    @Test
    void shouldReturnMovementWithAccountNumbers() {
        when(movementRepository.findWithAccountsById(1L)).thenReturn(Optional.of(movement()));

        MovementResponse response = movementService.findById(1L);

        assertThat(response.toAccountNumber()).isEqualTo("5700000001");
        assertThat(response.fromAccountNumber()).isNull();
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
    void shouldFilterMovementsByAccountWhenProvided() {
        PageRequest pageable = PageRequest.of(0, 20);

        when(movementRepository.findByAccountNumber("5700000001", pageable))
                .thenReturn(new PageImpl<>(List.of(movement()), pageable, 1));

        assertThat(movementService.findAll("5700000001", pageable).content()).hasSize(1);
        verify(movementRepository, never()).findAll(pageable);
    }

    @Test
    void shouldListAllMovementsWhenAccountIsMissing() {
        PageRequest pageable = PageRequest.of(0, 20);

        when(movementRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(movement()), pageable, 1));

        assertThat(movementService.findAll(null, pageable).totalElements()).isEqualTo(1);
    }

    @Test
    void shouldChangeOnlyDescription() {
        Movement movement = movement();
        when(movementRepository.findWithAccountsById(1L)).thenReturn(Optional.of(movement));
        when(movementRepository.saveAndFlush(movement)).thenReturn(movement);

        MovementResponse response = movementService.patch(1L, new MovementPatchRequest("Salary"));

        assertThat(response.description()).isEqualTo("Salary");
        assertThat(response.amount()).isEqualByComparingTo("600.00");
        assertThat(response.movementType()).isEqualTo(MovementType.DEPOSIT);
    }

    private Movement movement() {
        Account account = new Account();

        account.setAccountNumber("5700000001");

        Movement movement = new Movement();

        movement.setId(1L);
        movement.setMovementType(MovementType.DEPOSIT);
        movement.setAmount(new BigDecimal("600.00"));
        movement.setToAccount(account);
        movement.setToBalanceAfter(new BigDecimal("700.00"));
        return movement;
    }
}
