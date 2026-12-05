package com.bankx.transfer.customer.application.service;

import com.bankx.transfer.customer.application.dto.request.ClientCreateRequest;
import com.bankx.transfer.customer.application.dto.request.ClientPatchRequest;
import com.bankx.transfer.customer.application.dto.request.ClientUpdateRequest;
import com.bankx.transfer.customer.application.dto.response.ClientResponse;
import com.bankx.transfer.customer.application.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

/**
 * Business operations for managing bank clients.
 */
public interface ClientService {

    /**
     * Creates a new client. The identification is used as the client identifier.
     *
     * @param request client data, including the plain text password to be hashed
     * @return the created client
     * @throws com.bankx.transfer.customer.domain.exception.BusinessException if the client already exists
     */
    ClientResponse create(ClientCreateRequest request);

    /**
     * Finds a client by its business identifier.
     *
     * @param clientId the client identifier
     * @return the client
     * @throws com.bankx.transfer.customer.domain.exception.BusinessException if the client does not exist
     */
    ClientResponse findByClientId(String clientId);

    /**
     * Lists clients page by page.
     *
     * @param pageable page number, size and sort
     * @return the requested page of clients
     */
    PageResponse<ClientResponse> findAll(Pageable pageable);

    /**
     * Replaces the editable data of a client.
     *
     * @param clientId the client identifier
     * @param request  the new client data
     * @return the updated client
     * @throws com.bankx.transfer.customer.domain.exception.BusinessException if the client does not exist
     */
    ClientResponse update(String clientId, ClientUpdateRequest request);

    /**
     * Partially updates a client. Only the non-null fields of the request are applied.
     *
     * @param clientId the client identifier
     * @param request  the fields to change
     * @return the updated client
     * @throws com.bankx.transfer.customer.domain.exception.BusinessException if the client does not exist
     */
    ClientResponse patch(String clientId, ClientPatchRequest request);

    /**
     * Logically deletes a client by setting its status to inactive. The operation is idempotent.
     *
     * @param clientId the client identifier
     * @throws com.bankx.transfer.customer.domain.exception.BusinessException if the client does not exist
     */
    void delete(String clientId);
}
