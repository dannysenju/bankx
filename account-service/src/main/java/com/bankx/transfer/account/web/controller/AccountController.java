package com.bankx.transfer.account.web.controller;

import com.bankx.transfer.account.application.dto.request.AccountCreateRequest;
import com.bankx.transfer.account.application.dto.request.AccountPatchRequest;
import com.bankx.transfer.account.application.dto.response.AccountResponse;
import com.bankx.transfer.account.application.dto.response.PageResponse;
import com.bankx.transfer.account.application.service.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * REST endpoints for account management under {@code /cuentas}. Accounts cannot be deleted.
 */
@RestController
@RequestMapping("/cuentas")
@RequiredArgsConstructor
@Tag(name = "Accounts", description = "Account management")
public class AccountController {

    private final AccountService accountService;

    /**
     * Opens an account for an active client.
     *
     * @param request account data
     * @return 201 with the created account and its location
     */
    @PostMapping
    @Operation(summary = "Create an account")
    public ResponseEntity<AccountResponse> create(@Valid @RequestBody AccountCreateRequest request) {
        AccountResponse response = accountService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{accountNumber}")
                .buildAndExpand(response.accountNumber())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    /**
     * Lists accounts page by page, optionally filtered by client.
     *
     * @param clientId optional client identifier
     * @param pageable page number, size (maximum 100) and sort
     * @return 200 with the requested page
     */
    @GetMapping
    @Operation(summary = "List accounts")
    public ResponseEntity<PageResponse<AccountResponse>> findAll(
            @RequestParam(required = false) String clientId,
            @ParameterObject @PageableDefault(sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(accountService.findAll(clientId, pageable));
    }

    /**
     * Returns an account by its number.
     *
     * @param accountNumber the account number
     * @return 200 with the account
     */
    @GetMapping("/{accountNumber}")
    @Operation(summary = "Get an account")
    public ResponseEntity<AccountResponse> findByAccountNumber(@PathVariable String accountNumber) {
        return ResponseEntity.ok(accountService.findByAccountNumber(accountNumber));
    }

    /**
     * Changes the status of an account.
     *
     * @param accountNumber the account number
     * @param request       the new status
     * @return 200 with the updated account
     */
    @PatchMapping("/{accountNumber}")
    @Operation(summary = "Change the account status")
    public ResponseEntity<AccountResponse> patch(@PathVariable String accountNumber,
                                                 @Valid @RequestBody AccountPatchRequest request) {
        return ResponseEntity.ok(accountService.patch(accountNumber, request));
    }
}
