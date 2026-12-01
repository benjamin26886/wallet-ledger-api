package com.nick.wallet.repository;

import com.nick.wallet.dto.CategoryTotalResponse;
import com.nick.wallet.model.EntryCategory;
import com.nick.wallet.model.EntryType;
import com.nick.wallet.model.LedgerEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {

    Optional<LedgerEntry> findByWalletIdAndIdempotencyKey(Long walletId, String idempotencyKey);

    Optional<LedgerEntry> findByReferenceIdAndType(UUID referenceId, EntryType type);

    // Explicit derived queries avoid PostgreSQL's "could not determine data type of parameter"
    // issue when optional filter parameters are null in a single JPQL query.
    Page<LedgerEntry> findByWalletId(Long walletId, Pageable pageable);

    Page<LedgerEntry> findByWalletIdAndType(Long walletId, EntryType type, Pageable pageable);

    Page<LedgerEntry> findByWalletIdAndCategory(Long walletId, EntryCategory category, Pageable pageable);

    Page<LedgerEntry> findByWalletIdAndTypeAndCategory(
            Long walletId,
            EntryType type,
            EntryCategory category,
            Pageable pageable
    );

    // Using half-open Instant bounds [start, end) lets the database use the (wallet_id, created_at)
    // index and behaves identically across PostgreSQL and H2 without DB-specific date functions.
    @Query("""
            SELECT new com.nick.wallet.dto.CategoryTotalResponse(e.category, SUM(e.amount), COUNT(e.id))
            FROM LedgerEntry e
            WHERE e.wallet.id = :walletId
              AND e.type = :type
              AND e.createdAt >= :start
              AND e.createdAt < :end
            GROUP BY e.category
            ORDER BY SUM(e.amount) DESC
            """)
    List<CategoryTotalResponse> summarizeByCategory(
            @Param("walletId") Long walletId,
            @Param("type") EntryType type,
            @Param("start") Instant start,
            @Param("end") Instant end
    );

    @Query("""
            SELECT new com.nick.wallet.repository.TypeTotal(e.type, SUM(e.amount))
            FROM LedgerEntry e
            WHERE e.wallet.id = :walletId
              AND e.createdAt >= :start
              AND e.createdAt < :end
            GROUP BY e.type
            """)
    List<TypeTotal> summarizeByType(
            @Param("walletId") Long walletId,
            @Param("start") Instant start,
            @Param("end") Instant end
    );
}
