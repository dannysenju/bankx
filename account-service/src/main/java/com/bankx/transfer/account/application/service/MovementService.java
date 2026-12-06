package com.bankx.transfer.account.application.service;

import com.bankx.transfer.account.application.dto.request.MovementCreateRequest;
import com.bankx.transfer.account.application.dto.request.MovementPatchRequest;
import com.bankx.transfer.account.application.dto.response.MovementCreationResult;
import com.bankx.transfer.account.application.dto.response.MovementResponse;
import com.bankx.transfer.account.application.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

/**
 * Business operations for account movements. Movements cannot be deleted and their amounts,
 * types and accounts cannot be changed once registered.
 */
public interface MovementService {

    /**
     * Registers a movement and updates the available balance of the affected accounts in one transaction.
     * The sign of the amount is relative to {@code accountNumber}: positive credits it, negative debits it.
     * Accounts are locked with a pessimistic write lock in ascending id order to serialize concurrent
     * movements and avoid deadlocks.
     *
     * @param request        movement data
     * @param idempotencyKey optional key; repeating a request with the same key returns the original movement
     * @return the movement and whether it is a replay of a previous request
     * @throws com.bankx.transfer.account.domain.exception.BusinessException if the request breaks a business rule,
     *                                                                       an account does not exist or is inactive,
     *                                                                       or the balance is not enough
     */
    MovementCreationResult create(MovementCreateRequest request, String idempotencyKey);

    /**
     * Finds a movement by its identifier.
     *
     * @param id the movement identifier
     * @return the movement
     * @throws com.bankx.transfer.account.domain.exception.BusinessException if the movement does not exist
     */
    MovementResponse findById(Long id);

    /**
     * Lists movements page by page, optionally filtered by an account that is either source or destination.
     *
     * @param accountNumber optional account number
     * @param pageable      page number, size and sort
     * @return the requested page of movements
     */
    PageResponse<MovementResponse> findAll(String accountNumber, Pageable pageable);

    /**
     * Changes the description of a movement. This is the only editable field.
     *
     * @param id      the movement identifier
     * @param request the new description
     * @return the updated movement
     * @throws com.bankx.transfer.account.domain.exception.BusinessException if the movement does not exist
     */
    MovementResponse patch(Long id, MovementPatchRequest request);
}
