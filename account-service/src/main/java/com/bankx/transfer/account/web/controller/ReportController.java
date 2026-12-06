package com.bankx.transfer.account.web.controller;

import com.bankx.transfer.account.application.dto.request.AccountStatementRequest;
import com.bankx.transfer.account.application.dto.response.AccountStatementResponse;
import com.bankx.transfer.account.application.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for reports under {@code /reportes}.
 */
@RestController
@RequestMapping("/reportes")
@RequiredArgsConstructor
@Tag(name = "Reports", description = "Account statements")
public class ReportController {

    private final ReportService reportService;

    /**
     * Generates the account statement of a client for a date range. POST is used so the client and
     * dates travel in the body; the operation does not change any data.
     *
     * @param request client identifier and date range, both dates inclusive
     * @return 200 with the account statement
     */
    @PostMapping
    @Operation(summary = "Generate an account statement")
    public ResponseEntity<AccountStatementResponse> accountStatement(@Valid @RequestBody AccountStatementRequest request) {
        return ResponseEntity.ok(reportService.accountStatement(request));
    }
}
