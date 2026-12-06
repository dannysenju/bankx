package com.bankx.transfer.account.application.service;

import com.bankx.transfer.account.application.dto.request.AccountStatementRequest;
import com.bankx.transfer.account.application.dto.response.AccountStatementResponse;

/**
 * Reporting operations over accounts and movements.
 */
public interface ReportService {

    /**
     * Builds the account statement of a client: every account with its balances and the movements
     * registered between the start and end dates, both inclusive. Days are evaluated in the report time zone.
     *
     * @param request client identifier and date range
     * @return the account statement
     * @throws com.bankx.transfer.account.domain.exception.BusinessException if the client does not exist
     *                                                                       or the date range is invalid
     */
    AccountStatementResponse accountStatement(AccountStatementRequest request);
}
