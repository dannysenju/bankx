package com.bankx.transfer.account.application.service;

import com.bankx.transfer.account.application.dto.request.AccountCreateRequest;
import com.bankx.transfer.account.application.dto.request.AccountPatchRequest;
import com.bankx.transfer.account.application.dto.response.AccountResponse;
import com.bankx.transfer.account.application.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

/**
 * Business operations for bank accounts. Accounts cannot be deleted.
 */
public interface AccountService {

    /**
     * Opens an account for an active client. The account number is generated from a database sequence
     * per account type, and the available balance starts at the initial balance.
     *
     * @param request account data
     * @return the created account
     * @throws com.bankx.transfer.account.domain.exception.BusinessException if the client does not exist or is inactive
     */
    AccountResponse create(AccountCreateRequest request);

    /**
     * Finds an account by its number.
     *
     * @param accountNumber the account number
     * @return the account
     * @throws com.bankx.transfer.account.domain.exception.BusinessException if the account does not exist
     */
    AccountResponse findByAccountNumber(String accountNumber);

    /**
     * Lists accounts page by page, optionally filtered by client.
     *
     * @param clientId optional client identifier
     * @param pageable page number, size and sort
     * @return the requested page of accounts
     */
    PageResponse<AccountResponse> findAll(String clientId, Pageable pageable);

    /**
     * Changes the status of an account. An account cannot be activated while its client is inactive.
     *
     * @param accountNumber the account number
     * @param request       the new status
     * @return the updated account
     * @throws com.bankx.transfer.account.domain.exception.BusinessException if the account does not exist
     *                                                                       or its client is inactive
     */
    AccountResponse patch(String accountNumber, AccountPatchRequest request);
}
