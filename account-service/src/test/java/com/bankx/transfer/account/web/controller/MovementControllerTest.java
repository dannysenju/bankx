package com.bankx.transfer.account.web.controller;

import com.bankx.transfer.account.application.dto.request.MovementCreateRequest;
import com.bankx.transfer.account.application.dto.request.MovementPatchRequest;
import com.bankx.transfer.account.application.dto.response.MovementCreationResult;
import com.bankx.transfer.account.application.dto.response.MovementResponse;
import com.bankx.transfer.account.application.dto.response.PageResponse;
import com.bankx.transfer.account.application.service.MovementService;
import com.bankx.transfer.account.domain.enums.MovementType;
import com.bankx.transfer.account.domain.exception.BusinessException;
import com.bankx.transfer.account.domain.exception.ErrorCode;
import com.bankx.transfer.account.web.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class MovementControllerTest {

    private static final String WITHDRAWAL_BODY = """
            {"accountNumber":"8900000001","movementType":"WITHDRAWAL","amount":-575}
            """;

    @Mock
    private MovementService movementService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new MovementController(movementService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .build();
    }

    @Test
    void shouldRegisterMovementAndReturnLocation() throws Exception {
        when(movementService.create(any(MovementCreateRequest.class), isNull()))
                .thenReturn(new MovementCreationResult(withdrawal(), false));

        mockMvc.perform(post("/movimientos").contentType(MediaType.APPLICATION_JSON).content(WITHDRAWAL_BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/movimientos/1"))
                .andExpect(jsonPath("$.signedAmount").value(-575.00))
                .andExpect(jsonPath("$.fromBalanceAfter").value(1425.00));
    }

    @Test
    void shouldPassIdempotencyKeyAndReturnOkOnReplay() throws Exception {
        when(movementService.create(any(MovementCreateRequest.class), eq("retry-1")))
                .thenReturn(new MovementCreationResult(withdrawal(), true));

        mockMvc.perform(post("/movimientos").header(MovementController.IDEMPOTENCY_KEY_HEADER, "retry-1")
                        .contentType(MediaType.APPLICATION_JSON).content(WITHDRAWAL_BODY))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist("Location"))
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void shouldRejectInvalidIdempotencyKey() throws Exception {
        mockMvc.perform(post("/movimientos").header(MovementController.IDEMPOTENCY_KEY_HEADER, "bad key!")
                        .contentType(MediaType.APPLICATION_JSON).content(WITHDRAWAL_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_REQUEST.getCode()));
        verifyNoInteractions(movementService);
    }

    @Test
    void shouldRejectInvalidMovementBody() throws Exception {
        mockMvc.perform(post("/movimientos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountNumber\":\"123\",\"movementType\":\"DEPOSIT\",\"amount\":10.999}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.violations.length()").value(2));
        verifyNoInteractions(movementService);
    }

    @Test
    void shouldReturnInsufficientBalanceMessage() throws Exception {
        when(movementService.create(any(MovementCreateRequest.class), isNull()))
                .thenThrow(new BusinessException(ErrorCode.INSUFFICIENT_BALANCE));

        mockMvc.perform(post("/movimientos").contentType(MediaType.APPLICATION_JSON).content(WITHDRAWAL_BODY))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("ACC-2001"))
                .andExpect(jsonPath("$.message").value("Saldo no disponible"));
    }

    @Test
    void shouldListMovementsNewestFirstByDefault() throws Exception {
        when(movementService.findAll(eq("5700000001"), any(Pageable.class)))
                .thenReturn(new PageResponse<>(List.of(deposit("Salary")), 0, 20, 1, 1));

        mockMvc.perform(get("/movimientos").param("accountNumber", "5700000001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].toAccountNumber").value("5700000001"));

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(movementService).findAll(eq("5700000001"), captor.capture());
        assertThat(captor.getValue().getSort().getOrderFor("createdAt"))
                .isEqualTo(Sort.Order.desc("createdAt"));
    }

    @Test
    void shouldReturnMovement() throws Exception {
        when(movementService.findById(1L)).thenReturn(deposit(null));

        mockMvc.perform(get("/movimientos/{id}", 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.movementType").value("DEPOSIT"))
                .andExpect(jsonPath("$.toBalanceAfter").value(700.00));
    }

    @Test
    void shouldReturnNotFoundWhenMovementDoesNotExist() throws Exception {
        when(movementService.findById(9L)).thenThrow(new BusinessException(ErrorCode.MOVEMENT_NOT_FOUND));

        mockMvc.perform(get("/movimientos/{id}", 9))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ACC-1004"));
    }

    @Test
    void shouldChangeDescription() throws Exception {
        when(movementService.patch(eq(1L), any(MovementPatchRequest.class))).thenReturn(deposit("Salary"));

        mockMvc.perform(patch("/movimientos/{id}", 1).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Salary\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Salary"));
    }

    @Test
    void shouldRejectDescriptionLongerThanAllowed() throws Exception {
        mockMvc.perform(patch("/movimientos/{id}", 1).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"" + "x".repeat(256) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.violations[0].field").value("description"));
        verifyNoInteractions(movementService);
    }

    @Test
    void shouldNotAllowReplacingOrDeletingMovements() throws Exception {
        mockMvc.perform(put("/movimientos/{id}", 1).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isMethodNotAllowed());
        mockMvc.perform(delete("/movimientos/{id}", 1))
                .andExpect(status().isMethodNotAllowed());
    }

    private MovementResponse deposit(String description) {
        return new MovementResponse(1L, MovementType.DEPOSIT, new BigDecimal("600.00"), new BigDecimal("600.00"),
                null, "5700000001", null, new BigDecimal("700.00"), null, null, description, null, null);
    }

    private MovementResponse withdrawal() {
        return new MovementResponse(1L, MovementType.WITHDRAWAL, new BigDecimal("575.00"), new BigDecimal("-575.00"),
                "8900000001", null, new BigDecimal("1425.00"), null, null, null, null, null, null);
    }
}
