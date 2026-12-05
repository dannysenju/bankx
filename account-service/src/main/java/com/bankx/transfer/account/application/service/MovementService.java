package com.bankx.transfer.account.application.service;

import com.bankx.transfer.account.application.dto.request.MovementPatchRequest;
import com.bankx.transfer.account.application.dto.response.MovementResponse;
import com.bankx.transfer.account.application.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

/**
 * Business operations for account movements. Movements cannot be deleted and their amounts,
 * types and accounts cannot be changed once registered.
 */
public interface MovementService {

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
