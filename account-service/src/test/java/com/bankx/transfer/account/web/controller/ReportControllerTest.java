package com.bankx.transfer.account.web.controller;

import com.bankx.transfer.account.application.dto.request.AccountStatementRequest;
import com.bankx.transfer.account.application.dto.response.AccountStatementResponse;
import com.bankx.transfer.account.application.service.ReportService;
import com.bankx.transfer.account.domain.exception.BusinessException;
import com.bankx.transfer.account.domain.exception.ErrorCode;
import com.bankx.transfer.account.web.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ReportControllerTest {

    @Mock
    private ReportService reportService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ReportController(reportService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldReturnStatementForBodyParameters() throws Exception {
        when(reportService.accountStatement(any(AccountStatementRequest.class))).thenReturn(
                new AccountStatementResponse("1045789632", "Marianela Montalvo", LocalDate.of(2022, 2, 1),
                        LocalDate.of(2022, 2, 10), "UTC", LocalDateTime.of(2022, 2, 11, 12, 0), List.of()));

        mockMvc.perform(post("/reportes").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clientId\":\"1045789632\",\"startDate\":\"2022-02-01\",\"endDate\":\"2022-02-10\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clientName").value("Marianela Montalvo"))
                .andExpect(jsonPath("$.startDate").value("2022-02-01"));

        ArgumentCaptor<AccountStatementRequest> captor = ArgumentCaptor.forClass(AccountStatementRequest.class);
        verify(reportService).accountStatement(captor.capture());
        assertThat(captor.getValue().endDate()).isEqualTo(LocalDate.of(2022, 2, 10));
    }

    @Test
    void shouldRejectMissingFields() throws Exception {
        mockMvc.perform(post("/reportes").contentType(MediaType.APPLICATION_JSON).content("{\"clientId\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_REQUEST.getCode()))
                .andExpect(jsonPath("$.violations.length()").value(4));
        verifyNoInteractions(reportService);
    }

    @Test
    void shouldRejectMalformedDate() throws Exception {
        mockMvc.perform(post("/reportes").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clientId\":\"1045789632\",\"startDate\":\"10/2/2022\",\"endDate\":\"2022-02-10\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.violations[0].field").value("startDate"));
    }

    @Test
    void shouldReturnBusinessErrorForInvertedRange() throws Exception {
        when(reportService.accountStatement(any(AccountStatementRequest.class)))
                .thenThrow(new BusinessException(ErrorCode.DATE_RANGE_INVERTED));

        mockMvc.perform(post("/reportes").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clientId\":\"1045789632\",\"startDate\":\"2022-02-10\",\"endDate\":\"2022-02-01\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ACC-3001"));
    }

    @Test
    void shouldNotExposeStatementThroughGet() throws Exception {
        mockMvc.perform(get("/reportes"))
                .andExpect(status().isMethodNotAllowed());
    }
}
