package com.bankx.transfer.customer.domain.repository;

import com.bankx.transfer.customer.domain.entity.Person;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PersonRepository extends JpaRepository<Person, Long> {

    boolean existsByIdentification(String identification);
}
