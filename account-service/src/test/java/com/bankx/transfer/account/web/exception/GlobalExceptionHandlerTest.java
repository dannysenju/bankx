package com.bankx.transfer.account.web.exception;

import com.bankx.transfer.account.domain.exception.BusinessException;
import com.bankx.transfer.account.domain.exception.ErrorCode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.TimeUnit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new SampleController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldReturnBusinessErrorCodeAndStatus() throws Exception {
        mockMvc.perform(get("/sample/business"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.RESOURCE_NOT_FOUND.getCode()))
                .andExpect(jsonPath("$.message").value(ErrorCode.RESOURCE_NOT_FOUND.getMessage()))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.path").value("/sample/business"));
    }

    @Test
    void shouldReturnFieldViolationsWhenBodyIsInvalid() throws Exception {
        mockMvc.perform(post("/sample/body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_REQUEST.getCode()))
                .andExpect(jsonPath("$.violations[0].field").value("name"));
    }

    @Test
    void shouldReturnInvalidRequestWhenParameterViolatesConstraint() throws Exception {
        mockMvc.perform(get("/sample/param").param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_REQUEST.getCode()))
                .andExpect(jsonPath("$.violations[0].field").value("size"));
    }

    @Test
    void shouldReturnInvalidRequestWhenPathVariableHasWrongType() throws Exception {
        mockMvc.perform(get("/sample/typed/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_REQUEST.getCode()))
                .andExpect(jsonPath("$.violations[0].field").value("id"));
    }

    @Test
    void shouldReturnMalformedRequestWhenBodyIsUnreadable() throws Exception {
        mockMvc.perform(post("/sample/body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.MALFORMED_REQUEST.getCode()));
    }

    @Test
    void shouldReturnMethodNotAllowedWhenMethodIsNotSupported() throws Exception {
        mockMvc.perform(delete("/sample/business"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value(ErrorCode.METHOD_NOT_ALLOWED.getCode()));
    }

    @Test
    void shouldReturnInternalErrorWhenExceptionIsUnexpected() throws Exception {
        mockMvc.perform(get("/sample/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value(ErrorCode.INTERNAL_ERROR.getCode()))
                .andExpect(jsonPath("$.message").value(ErrorCode.INTERNAL_ERROR.getMessage()));
    }

    @Test
    void shouldReturnConflictWhenDataIntegrityIsViolated() throws Exception {
        mockMvc.perform(get("/sample/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.DATA_CONFLICT.getCode()));
    }

    @Test
    void shouldReturnConflictWhenOptimisticLockFails() throws Exception {
        mockMvc.perform(get("/sample/optimistic"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.CONCURRENT_MODIFICATION.getCode()));
    }

    @Test
    void shouldReturnConflictWhenLockCannotBeAcquired() throws Exception {
        mockMvc.perform(get("/sample/pessimistic"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.CONCURRENT_MODIFICATION.getCode()));
    }

    @Test
    void shouldReturnFieldNameWhenEnumValueIsInvalid() throws Exception {
        mockMvc.perform(post("/sample/enum")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"unit\":\"YEARS\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_REQUEST.getCode()))
                .andExpect(jsonPath("$.violations[0].field").value("unit"));
    }

    record EnumRequest(TimeUnit unit) {
    }

    record SampleRequest(@NotBlank String name) {
    }

    @RestController
    @RequestMapping("/sample")
    static class SampleController {

        @GetMapping("/business")
        void business() {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        }

        @PostMapping("/body")
        void body(@Valid @RequestBody SampleRequest request) {
        }

        @GetMapping("/param")
        void param(@RequestParam @Min(1) int size) {
        }

        @GetMapping("/typed/{id}")
        void typed(@PathVariable Long id) {
        }

        @GetMapping("/conflict")
        void conflict() {
            throw new DataIntegrityViolationException("duplicate");
        }

        @GetMapping("/optimistic")
        void optimistic() {
            throw new ObjectOptimisticLockingFailureException(Object.class, 1L);
        }

        @GetMapping("/pessimistic")
        void pessimistic() {
            throw new CannotAcquireLockException("Deadlock found when trying to get lock");
        }

        @PostMapping("/enum")
        void enumBody(@RequestBody EnumRequest request) {
        }

        @GetMapping("/unexpected")
        void unexpected() {
            throw new IllegalStateException("boom");
        }
    }
}
