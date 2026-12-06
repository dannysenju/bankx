package com.bankx.transfer.account.web.controller;

import com.bankx.transfer.account.application.dto.request.MovementCreateRequest;
import com.bankx.transfer.account.application.dto.request.MovementPatchRequest;
import com.bankx.transfer.account.application.dto.response.MovementCreationResult;
import com.bankx.transfer.account.application.dto.response.MovementResponse;
import com.bankx.transfer.account.application.dto.response.PageResponse;
import com.bankx.transfer.account.application.service.MovementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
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
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * REST endpoints for account movements under {@code /movimientos}. Movements cannot be deleted.
 */
@RestController
@RequestMapping("/movimientos")
@RequiredArgsConstructor
@Tag(name = "Movements", description = "Account movements")
public class MovementController {

    public static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";

    private final MovementService movementService;

    /**
     * Registers a movement and updates the available balance. The amount sign is relative to
     * {@code accountNumber}: positive credits the account and negative debits it.
     *
     * @param idempotencyKey optional key to safely retry the same request without duplicating the movement
     * @param request        movement data
     * @return 201 with the new movement, or 200 with the original movement when the key was already used
     */
    @PostMapping
    @Operation(summary = "Register a movement")
    public ResponseEntity<MovementResponse> create(
            @RequestHeader(name = IDEMPOTENCY_KEY_HEADER, required = false)
            @Pattern(regexp = "^[A-Za-z0-9_-]{1,64}$", message = "must contain up to 64 letters, digits, - or _")
            String idempotencyKey,
            @Valid @RequestBody MovementCreateRequest request) {
        MovementCreationResult result = movementService.create(request, idempotencyKey);

        if (result.replayed()) {
            return ResponseEntity.ok(result.movement());
        }

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(result.movement().id())
                .toUri();

        return ResponseEntity.created(location).body(result.movement());
    }

    /**
     * Lists movements page by page, newest first, optionally filtered by account.
     *
     * @param accountNumber optional account number, matched as source or destination
     * @param pageable      page number, size (maximum 100) and sort
     * @return 200 with the requested page
     */
    @GetMapping
    @Operation(summary = "List movements")
    public ResponseEntity<PageResponse<MovementResponse>> findAll(
            @RequestParam(required = false) String accountNumber,
            @ParameterObject @PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(movementService.findAll(accountNumber, pageable));
    }

    /**
     * Returns a movement by its identifier.
     *
     * @param id the movement identifier
     * @return 200 with the movement
     */
    @GetMapping("/{id}")
    @Operation(summary = "Get a movement")
    public ResponseEntity<MovementResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(movementService.findById(id));
    }

    /**
     * Changes the description of a movement. Amount, type and accounts cannot be changed.
     *
     * @param id      the movement identifier
     * @param request the new description
     * @return 200 with the updated movement
     */
    @PatchMapping("/{id}")
    @Operation(summary = "Change the movement description")
    public ResponseEntity<MovementResponse> patch(@PathVariable Long id,
                                                  @Valid @RequestBody MovementPatchRequest request) {
        return ResponseEntity.ok(movementService.patch(id, request));
    }
}
