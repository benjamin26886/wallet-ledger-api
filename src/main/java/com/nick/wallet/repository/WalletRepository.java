package com.nick.wallet.repository;

import com.nick.wallet.model.Wallet;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface WalletRepository extends JpaRepository<Wallet, Long> {

    Optional<Wallet> findByUserEmailAndCurrency(String email, String currency);

    // Lightweight ID lookup so transfers can sort wallet IDs and acquire row locks
    // before loading the actual Wallet entities into the persistence context.
    @Query("SELECT w.id FROM Wallet w WHERE w.user.email = :email AND w.currency = :currency")
    Optional<Long> findIdByUserEmailAndCurrency(@Param("email") String email, @Param("currency") String currency);

    // Issues SELECT ... FOR UPDATE on a single wallet row to serialize concurrent balance updates.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT w FROM Wallet w WHERE w.id = :id")
    Optional<Wallet> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT w FROM Wallet w WHERE w.user.email = :email AND w.currency = :currency")
    Optional<Wallet> findByUserEmailAndCurrencyForUpdate(
            @Param("email") String email,
            @Param("currency") String currency
    );
}
