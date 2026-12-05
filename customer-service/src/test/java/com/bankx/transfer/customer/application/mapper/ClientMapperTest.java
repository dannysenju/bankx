package com.bankx.transfer.customer.application.mapper;

import com.bankx.transfer.customer.application.dto.request.ClientCreateRequest;
import com.bankx.transfer.customer.application.dto.request.ClientPatchRequest;
import com.bankx.transfer.customer.application.dto.request.ClientUpdateRequest;
import com.bankx.transfer.customer.application.dto.response.ClientResponse;
import com.bankx.transfer.customer.domain.entity.Client;
import com.bankx.transfer.customer.domain.enums.ClientStatus;
import com.bankx.transfer.customer.domain.enums.Gender;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class ClientMapperTest {

    @Test
    void shouldUseIdentificationAsClientIdAndTrimName() {
        ClientCreateRequest request = new ClientCreateRequest("  Jose Lema ", Gender.M, LocalDate.of(1985, 3, 12),
                "1061715643", "Otavalo", "098254785", "1234", ClientStatus.ACTIVE);
        Client client = ClientMapper.toEntity(request, "hash");

        assertThat(client.getClientId()).isEqualTo("1061715643");
        assertThat(client.getIdentification()).isEqualTo("1061715643");
        assertThat(client.getName()).isEqualTo("Jose Lema");
        assertThat(client.getPassword()).isEqualTo("hash");
    }

    @Test
    void shouldReplaceAllEditableFields() {
        Client client = baseClient();

        ClientMapper.apply(client, new ClientUpdateRequest("Ana", Gender.F, LocalDate.of(1990, 1, 1),
                null, "0991111111", ClientStatus.INACTIVE));

        assertThat(client.getName()).isEqualTo("Ana");
        assertThat(client.getGender()).isEqualTo(Gender.F);
        assertThat(client.getAddress()).isNull();
        assertThat(client.getStatus()).isEqualTo(ClientStatus.INACTIVE);
        assertThat(client.getClientId()).isEqualTo("1061715643");
    }

    @Test
    void shouldKeepFieldsThatAreNullInPatch() {
        Client client = baseClient();

        ClientMapper.apply(client, new ClientPatchRequest(null, null, null, "New address", null, null, null));

        assertThat(client.getAddress()).isEqualTo("New address");
        assertThat(client.getName()).isEqualTo("Jose Lema");
        assertThat(client.getPhone()).isEqualTo("098254785");
        assertThat(client.getStatus()).isEqualTo(ClientStatus.ACTIVE);
    }

    @Test
    void shouldNotExposePasswordInResponse() {
        ClientResponse response = ClientMapper.toResponse(baseClient());

        assertThat(response.clientId()).isEqualTo("1061715643");
        assertThat(response.toString()).doesNotContain("stored-hash");
    }

    private Client baseClient() {
        Client client = new Client();

        client.setClientId("1061715643");
        client.setIdentification("1061715643");
        client.setName("Jose Lema");
        client.setGender(Gender.M);
        client.setBirthDate(LocalDate.of(1985, 3, 12));
        client.setAddress("Otavalo");
        client.setPhone("098254785");
        client.setPassword("stored-hash");
        client.setStatus(ClientStatus.ACTIVE);
        return client;
    }
}
