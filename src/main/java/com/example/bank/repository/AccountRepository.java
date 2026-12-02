package com.example.bank.repository;

import com.example.bank.entity.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import javax.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {

    Optional<Account> findByUserId(Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.user.id = :userId")
    Optional<Account> findByUserIdForUpdate(@Param("userId") Long userId);

    /**
     * Increases every balance by {@code rate}, but not above {@code initial_balance * maxRatio}.
     * Rows are locked in user_id order - the same order the transfer uses, so the two
     * operations can't deadlock each other.
     */
    @Modifying
    @Query(value = "UPDATE account a "
            + "SET balance = LEAST(ROUND(a.balance * (1 + :rate), 2), ROUND(a.initial_balance * :maxRatio, 2)) "
            + "FROM (SELECT id FROM account "
            + "      WHERE balance < ROUND(initial_balance * :maxRatio, 2) "
            + "      ORDER BY user_id FOR UPDATE) locked "
            + "WHERE a.id = locked.id", nativeQuery = true)
    int accrueInterest(@Param("rate") BigDecimal rate, @Param("maxRatio") BigDecimal maxRatio);
}
