package com.bankx.transfer.account.domain.repository;

import com.bankx.transfer.account.domain.entity.Movement;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovementRepository extends JpaRepository<Movement, Long> {
}
