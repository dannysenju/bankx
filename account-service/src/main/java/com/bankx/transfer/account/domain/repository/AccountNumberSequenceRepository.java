package com.bankx.transfer.account.domain.repository;

import com.bankx.transfer.account.domain.entity.AccountNumberSequence;
import com.bankx.transfer.account.domain.enums.AccountType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AccountNumberSequenceRepository extends JpaRepository<AccountNumberSequence, AccountType> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from AccountNumberSequence s where s.accountType = :accountType")
    Optional<AccountNumberSequence> findByIdForUpdate(@Param("accountType") AccountType accountType);
}
