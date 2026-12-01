package com.nick.wallet.repository;

import com.nick.wallet.model.EntryType;

import java.math.BigDecimal;

/**
 * Lightweight projection for JPQL aggregate queries grouped by EntryType.
 */
public record TypeTotal(EntryType type, BigDecimal totalAmount) {
}
