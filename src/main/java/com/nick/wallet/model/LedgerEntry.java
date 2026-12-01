package com.nick.wallet.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;

/**
 * Append-only record of every balance change on a wallet.
 * Instead of overwriting history, every deposit, expense, or transfer writes a new entry
 * along with the resulting balance snapshot so the ledger can always be audited.
 */
@Entity
@Table(
        name = "ledger_entries",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_ledger_wallet_idempotency",
                columnNames = {"wallet_id", "idempotency_key"}
        )
)
public class LedgerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "wallet_id", nullable = false)
    private Wallet wallet;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EntryType type;

    // Stored as a positive number; the direction (inflow vs outflow) comes from `type`.
    @Column(nullable = false, precision = 19, scale = Wallet.MONEY_SCALE)
    private BigDecimal amount;

    @Column(name = "balance_after", nullable = false, precision = 19, scale = Wallet.MONEY_SCALE)
    private BigDecimal balanceAfter;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EntryCategory category;

    @Column(length = 255)
    private String description;

    // Links the two sides (TRANSFER_OUT and TRANSFER_IN) of a wallet-to-wallet transfer.
    @Column(name = "reference_id")
    private UUID referenceId;

    // Optional client-supplied key used to safely replay retried write requests without double-charging.
    @Column(name = "idempotency_key", length = 128)
    private String idempotencyKey;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected LedgerEntry() {
        // Required by JPA
    }

    public LedgerEntry(
            Wallet wallet,
            EntryType type,
            BigDecimal amount,
            BigDecimal balanceAfter,
            EntryCategory category,
            String description,
            UUID referenceId,
            String idempotencyKey
    ) {
        this.wallet = wallet;
        this.type = type;
        this.amount = amount.setScale(Wallet.MONEY_SCALE, RoundingMode.HALF_UP);
        this.balanceAfter = balanceAfter.setScale(Wallet.MONEY_SCALE, RoundingMode.HALF_UP);
        this.category = category;
        this.description = description;
        this.referenceId = referenceId;
        this.idempotencyKey = idempotencyKey;
    }

    @PrePersist
    void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Wallet getWallet() {
        return wallet;
    }

    public void setWallet(Wallet wallet) {
        this.wallet = wallet;
    }

    public EntryType getType() {
        return type;
    }

    public void setType(EntryType type) {
        this.type = type;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public BigDecimal getBalanceAfter() {
        return balanceAfter;
    }

    public void setBalanceAfter(BigDecimal balanceAfter) {
        this.balanceAfter = balanceAfter;
    }

    public EntryCategory getCategory() {
        return category;
    }

    public void setCategory(EntryCategory category) {
        this.category = category;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public UUID getReferenceId() {
        return referenceId;
    }

    public void setReferenceId(UUID referenceId) {
        this.referenceId = referenceId;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
