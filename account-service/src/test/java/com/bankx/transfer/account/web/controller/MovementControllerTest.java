package com.bankx.transfer.account.web.controller;

import com.bankx.transfer.account.application.dto.request.MovementPatchRequest;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class MovementControllerTest {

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
    void shouldListMovementsNewestFirstByDefault() throws Exception {
        when(movementService.findAll(eq("5700000001"), any(Pageable.class)))
                .thenReturn(new PageResponse<>(List.of(response("Salary")), 0, 20, 1, 1));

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
        when(movementService.findById(1L)).thenReturn(response(null));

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
        when(movementService.patch(eq(1L), any(MovementPatchRequest.class))).thenReturn(response("Salary"));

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

    private MovementResponse response(String description) {
        return new MovementResponse(1L, MovementType.DEPOSIT, new BigDecimal("600.00"), null, "5700000001",
                null, new BigDecimal("700.00"), null, null, description, null, null);
    }
}
