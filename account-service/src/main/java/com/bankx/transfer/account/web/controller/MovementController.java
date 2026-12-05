package com.bankx.transfer.account.web.controller;

import com.bankx.transfer.account.application.dto.request.MovementPatchRequest;
import com.bankx.transfer.account.application.dto.response.MovementResponse;
import com.bankx.transfer.account.application.dto.response.PageResponse;
import com.bankx.transfer.account.application.service.MovementService;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for account movements under {@code /movimientos}. Movements cannot be deleted.
 */
@RestController
@RequestMapping("/movimientos")
@RequiredArgsConstructor
@Tag(name = "Movements", description = "Account movements")
public class MovementController {

    private final MovementService movementService;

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
