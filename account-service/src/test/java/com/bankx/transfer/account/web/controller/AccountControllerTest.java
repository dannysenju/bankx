package com.bankx.transfer.account.web.controller;

import com.bankx.transfer.account.application.dto.request.AccountCreateRequest;
import com.bankx.transfer.account.application.dto.request.AccountPatchRequest;
import com.bankx.transfer.account.application.dto.response.AccountResponse;
import com.bankx.transfer.account.application.dto.response.PageResponse;
import com.bankx.transfer.account.application.service.AccountService;
import com.bankx.transfer.account.domain.enums.AccountStatus;
import com.bankx.transfer.account.domain.enums.AccountType;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AccountControllerTest {

    private static final String ACCOUNT_NUMBER = "8900000001";

    @Mock
    private AccountService accountService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AccountController(accountService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .build();
    }

    @Test
    void shouldCreateAccountAndReturnLocation() throws Exception {
        when(accountService.create(any(AccountCreateRequest.class))).thenReturn(response(AccountStatus.ACTIVE));

        mockMvc.perform(post("/cuentas").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"clientId":"1061715643","accountType":"SAVINGS","initialBalance":2000,"status":"ACTIVE"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/cuentas/" + ACCOUNT_NUMBER))
                .andExpect(jsonPath("$.accountNumber").value(ACCOUNT_NUMBER))
                .andExpect(jsonPath("$.availableBalance").value(2000.00));
    }

    @Test
    void shouldRejectNegativeOrTooPreciseInitialBalance() throws Exception {
        mockMvc.perform(post("/cuentas").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"clientId":"1061715643","accountType":"SAVINGS","initialBalance":-1.555,"status":"ACTIVE"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_REQUEST.getCode()))
                .andExpect(jsonPath("$.violations.length()").value(2));
        verifyNoInteractions(accountService);
    }

    @Test
    void shouldReturnNotFoundWhenClientIsUnknown() throws Exception {
        when(accountService.create(any(AccountCreateRequest.class)))
                .thenThrow(new BusinessException(ErrorCode.CLIENT_NOT_FOUND));

        mockMvc.perform(post("/cuentas").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"clientId":"1061715643","accountType":"WALLET","initialBalance":0,"status":"ACTIVE"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ACC-1002"));
    }

    @Test
    void shouldListAccountsOfClient() throws Exception {
        when(accountService.findAll(eq("1061715643"), any(Pageable.class)))
                .thenReturn(new PageResponse<>(List.of(response(AccountStatus.ACTIVE)), 0, 20, 1, 1));

        mockMvc.perform(get("/cuentas").param("clientId", "1061715643"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].accountNumber").value(ACCOUNT_NUMBER));
    }

    @Test
    void shouldListAllAccountsWithoutFilter() throws Exception {
        when(accountService.findAll(isNull(), any(Pageable.class)))
                .thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0));

        mockMvc.perform(get("/cuentas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void shouldReturnAccount() throws Exception {
        when(accountService.findByAccountNumber(ACCOUNT_NUMBER)).thenReturn(response(AccountStatus.ACTIVE));

        mockMvc.perform(get("/cuentas/{accountNumber}", ACCOUNT_NUMBER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountType").value("SAVINGS"));
    }

    @Test
    void shouldChangeAccountStatus() throws Exception {
        when(accountService.patch(eq(ACCOUNT_NUMBER), any(AccountPatchRequest.class)))
                .thenReturn(response(AccountStatus.INACTIVE));

        mockMvc.perform(patch("/cuentas/{accountNumber}", ACCOUNT_NUMBER).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INACTIVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INACTIVE"));

        ArgumentCaptor<AccountPatchRequest> captor = ArgumentCaptor.forClass(AccountPatchRequest.class);
        verify(accountService).patch(eq(ACCOUNT_NUMBER), captor.capture());
        assertThat(captor.getValue().status()).isEqualTo(AccountStatus.INACTIVE);
    }

    @Test
    void shouldReturnUnprocessableWhenActivatingAccountOfInactiveClient() throws Exception {
        when(accountService.patch(eq(ACCOUNT_NUMBER), any(AccountPatchRequest.class)))
                .thenThrow(new BusinessException(ErrorCode.CLIENT_INACTIVE));

        mockMvc.perform(patch("/cuentas/{accountNumber}", ACCOUNT_NUMBER).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACTIVE\"}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("ACC-1003"));
    }

    @Test
    void shouldNotAllowDeletingAccounts() throws Exception {
        mockMvc.perform(delete("/cuentas/{accountNumber}", ACCOUNT_NUMBER))
                .andExpect(status().isMethodNotAllowed());
    }

    private AccountResponse response(AccountStatus status) {
        return new AccountResponse(ACCOUNT_NUMBER, AccountType.SAVINGS, new BigDecimal("2000.00"),
                new BigDecimal("2000.00"), status, "1061715643", null, null);
    }
}
