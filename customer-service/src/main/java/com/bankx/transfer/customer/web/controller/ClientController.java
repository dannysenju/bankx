package com.bankx.transfer.customer.web.controller;

import com.bankx.transfer.customer.application.dto.request.ClientCreateRequest;
import com.bankx.transfer.customer.application.dto.request.ClientPatchRequest;
import com.bankx.transfer.customer.application.dto.request.ClientUpdateRequest;
import com.bankx.transfer.customer.application.dto.response.ClientResponse;
import com.bankx.transfer.customer.application.dto.response.PageResponse;
import com.bankx.transfer.customer.application.service.ClientService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * REST endpoints for client management under {@code /clientes}.
 */
@RestController
@RequestMapping("/clientes")
@RequiredArgsConstructor
@Tag(name = "Clients", description = "Client management")
public class ClientController {

    private final ClientService clientService;

    /**
     * Creates a client.
     *
     * @param request client data
     * @return 201 with the created client and its location
     */
    @PostMapping
    @Operation(summary = "Create a client")
    public ResponseEntity<ClientResponse> create(@Valid @RequestBody ClientCreateRequest request) {
        ClientResponse response = clientService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{clientId}")
                .buildAndExpand(response.clientId())
                .toUri();

        return ResponseEntity.created(location).body(response);
    }

    /**
     * Lists clients page by page.
     *
     * @param pageable page number, size (maximum 100) and sort
     * @return 200 with the requested page
     */
    @GetMapping
    @Operation(summary = "List clients")
    public ResponseEntity<PageResponse<ClientResponse>> findAll(@ParameterObject @PageableDefault(sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(clientService.findAll(pageable));
    }

    /**
     * Returns a client by its identifier.
     *
     * @param clientId the client identifier
     * @return 200 with the client
     */
    @GetMapping("/{clientId}")
    @Operation(summary = "Get a client")
    public ResponseEntity<ClientResponse> findByClientId(@PathVariable String clientId) {
        return ResponseEntity.ok(clientService.findByClientId(clientId));
    }

    /**
     * Replaces the editable data of a client.
     *
     * @param clientId the client identifier
     * @param request  the new client data
     * @return 200 with the updated client
     */
    @PutMapping("/{clientId}")
    @Operation(summary = "Replace a client")
    public ResponseEntity<ClientResponse> update(@PathVariable String clientId,
                                                 @Valid @RequestBody ClientUpdateRequest request) {
        return ResponseEntity.ok(clientService.update(clientId, request));
    }

    /**
     * Partially updates a client.
     *
     * @param clientId the client identifier
     * @param request  the fields to change
     * @return 200 with the updated client
     */
    @PatchMapping("/{clientId}")
    @Operation(summary = "Partially update a client")
    public ResponseEntity<ClientResponse> patch(@PathVariable String clientId,
                                                @Valid @RequestBody ClientPatchRequest request) {
        return ResponseEntity.ok(clientService.patch(clientId, request));
    }

    /**
     * Logically deletes a client by setting it inactive.
     *
     * @param clientId the client identifier
     * @return 204 with no content
     */
    @DeleteMapping("/{clientId}")
    @Operation(summary = "Delete a client (logical delete)")
    public ResponseEntity<Void> delete(@PathVariable String clientId) {
        clientService.delete(clientId);
        return ResponseEntity.noContent().build();
    }
}
