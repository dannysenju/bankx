package com.bankx.transfer.customer.domain.repository;

import com.bankx.transfer.customer.domain.entity.Client;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ClientRepository extends JpaRepository<Client, Long> {

    Optional<Client> findByClientId(String clientId);

    boolean existsByClientId(String clientId);
}
