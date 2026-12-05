package com.bankx.transfer.customer.web.controller;

import com.bankx.transfer.customer.application.dto.request.ClientCreateRequest;
import com.bankx.transfer.customer.application.dto.request.ClientPatchRequest;
import com.bankx.transfer.customer.application.dto.request.ClientUpdateRequest;
import com.bankx.transfer.customer.application.dto.response.ClientResponse;
import com.bankx.transfer.customer.application.dto.response.PageResponse;
import com.bankx.transfer.customer.application.service.ClientService;
import com.bankx.transfer.customer.domain.enums.ClientStatus;
import com.bankx.transfer.customer.domain.enums.Gender;
import com.bankx.transfer.customer.domain.exception.BusinessException;
import com.bankx.transfer.customer.domain.exception.ErrorCode;
import com.bankx.transfer.customer.web.exception.GlobalExceptionHandler;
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

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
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
class ClientControllerTest {

    private static final String CLIENT_ID = "1061715643";
    private static final String CREATE_BODY = """
            {"name":"Jose Lema","gender":"M","birthDate":"1985-03-12","identification":"1061715643",
             "address":"Otavalo sn y principal","phone":"098254785","password":"1234","status":"ACTIVE"}
            """;

    @Mock
    private ClientService clientService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ClientController(clientService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .build();
    }

    @Test
    void shouldCreateClientAndReturnLocation() throws Exception {
        when(clientService.create(any(ClientCreateRequest.class))).thenReturn(response(ClientStatus.ACTIVE));

        mockMvc.perform(post("/clientes").contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/clientes/" + CLIENT_ID))
                .andExpect(jsonPath("$.clientId").value(CLIENT_ID))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void shouldRejectInvalidCreateRequest() throws Exception {
        mockMvc.perform(post("/clientes").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"gender\":\"M\",\"identification\":\"abc\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_REQUEST.getCode()));
        verifyNoInteractions(clientService);
    }

    @Test
    void shouldReturnFieldWhenEnumValueIsInvalid() throws Exception {
        mockMvc.perform(post("/clientes").contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_BODY.replace("\"gender\":\"M\"", "\"gender\":\"X\"")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_REQUEST.getCode()))
                .andExpect(jsonPath("$.violations[0].field").value("gender"));
    }

    @Test
    void shouldReturnConflictWhenClientExists() throws Exception {
        when(clientService.create(any(ClientCreateRequest.class)))
                .thenThrow(new BusinessException(ErrorCode.CLIENT_ALREADY_EXISTS));

        mockMvc.perform(post("/clientes").contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CUS-1002"))
                .andExpect(jsonPath("$.message").value("Client already exists"));
    }

    @Test
    void shouldListClientsWithPagination() throws Exception {
        when(clientService.findAll(any(Pageable.class)))
                .thenReturn(new PageResponse<>(List.of(response(ClientStatus.ACTIVE)), 1, 5, 6, 2));

        mockMvc.perform(get("/clientes").param("page", "1").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].clientId").value(CLIENT_ID))
                .andExpect(jsonPath("$.totalPages").value(2));

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);

        verify(clientService).findAll(captor.capture());
        assertThat(captor.getValue().getPageNumber()).isEqualTo(1);
        assertThat(captor.getValue().getPageSize()).isEqualTo(5);
    }

    @Test
    void shouldReturnClient() throws Exception {
        when(clientService.findByClientId(CLIENT_ID)).thenReturn(response(ClientStatus.ACTIVE));

        mockMvc.perform(get("/clientes/{clientId}", CLIENT_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Jose Lema"));
    }

    @Test
    void shouldReturnNotFoundWhenClientDoesNotExist() throws Exception {
        when(clientService.findByClientId(CLIENT_ID)).thenThrow(new BusinessException(ErrorCode.CLIENT_NOT_FOUND));

        mockMvc.perform(get("/clientes/{clientId}", CLIENT_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CUS-1001"));
    }

    @Test
    void shouldReplaceClient() throws Exception {
        when(clientService.update(eq(CLIENT_ID), any(ClientUpdateRequest.class)))
                .thenReturn(response(ClientStatus.ACTIVE));

        mockMvc.perform(put("/clientes/{clientId}", CLIENT_ID).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Jose Lema","gender":"M","birthDate":"1985-03-12",
                                 "phone":"098254785","status":"ACTIVE"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clientId").value(CLIENT_ID));
    }

    @Test
    void shouldPatchClient() throws Exception {
        when(clientService.patch(eq(CLIENT_ID), any(ClientPatchRequest.class)))
                .thenReturn(response(ClientStatus.ACTIVE));

        mockMvc.perform(patch("/clientes/{clientId}", CLIENT_ID).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"0999999999\"}"))
                .andExpect(status().isOk());

        ArgumentCaptor<ClientPatchRequest> captor = ArgumentCaptor.forClass(ClientPatchRequest.class);

        verify(clientService).patch(eq(CLIENT_ID), captor.capture());
        assertThat(captor.getValue().phone()).isEqualTo("0999999999");
        assertThat(captor.getValue().name()).isNull();
    }

    @Test
    void shouldDeleteClient() throws Exception {
        mockMvc.perform(delete("/clientes/{clientId}", CLIENT_ID))
                .andExpect(status().isNoContent());

        verify(clientService).delete(CLIENT_ID);
    }

    @Test
    void shouldReturnNotFoundWhenDeletingUnknownClient() throws Exception {
        doThrow(new BusinessException(ErrorCode.CLIENT_NOT_FOUND)).when(clientService).delete(CLIENT_ID);

        mockMvc.perform(delete("/clientes/{clientId}", CLIENT_ID))
                .andExpect(status().isNotFound());
    }

    private ClientResponse response(ClientStatus status) {
        return new ClientResponse(CLIENT_ID, "Jose Lema", Gender.M, LocalDate.of(1985, 3, 12), CLIENT_ID,
                "Otavalo sn y principal", "098254785", status, null, null);
    }
}
