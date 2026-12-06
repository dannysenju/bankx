package com.bankx.transfer.account.domain.repository;

import com.bankx.transfer.account.domain.entity.Movement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MovementRepository extends JpaRepository<Movement, Long> {

    @EntityGraph(attributePaths = {"fromAccount", "toAccount"})
    Optional<Movement> findWithAccountsById(Long id);

    @EntityGraph(attributePaths = {"fromAccount", "toAccount"})
    Optional<Movement> findWithAccountsByIdempotencyKey(String idempotencyKey);

    @Query("""
            select m from Movement m
            left join fetch m.fromAccount
            left join fetch m.toAccount
            where (m.fromAccount.id in :accountIds or m.toAccount.id in :accountIds)
              and m.createdAt >= :from and m.createdAt < :to
            order by m.createdAt, m.id
            """)
    List<Movement> findForStatement(@Param("accountIds") Collection<Long> accountIds,
                                    @Param("from") LocalDateTime from,
                                    @Param("to") LocalDateTime to);

    @Override
    @EntityGraph(attributePaths = {"fromAccount", "toAccount"})
    Page<Movement> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"fromAccount", "toAccount"})
    @Query(value = """
            select m from Movement m
            left join m.fromAccount fa
            left join m.toAccount ta
            where fa.accountNumber = :accountNumber or ta.accountNumber = :accountNumber
            """,
            countQuery = """
                    select count(m) from Movement m
                    left join m.fromAccount fa
                    left join m.toAccount ta
                    where fa.accountNumber = :accountNumber or ta.accountNumber = :accountNumber
                    """)
    Page<Movement> findByAccountNumber(@Param("accountNumber") String accountNumber, Pageable pageable);
}
