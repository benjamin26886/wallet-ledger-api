package com.nick.wallet.dto;

import com.nick.wallet.model.EntryCategory;
import com.nick.wallet.model.Wallet;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record CategoryTotalResponse(
        EntryCategory category,
        BigDecimal totalAmount,
        Long transactionCount
) {
    public CategoryTotalResponse {
        totalAmount = totalAmount == null
                ? BigDecimal.ZERO.setScale(Wallet.MONEY_SCALE, RoundingMode.HALF_UP)
                : totalAmount.setScale(Wallet.MONEY_SCALE, RoundingMode.HALF_UP);
    }
}
