package com.paylink.backend.features.wallet.api.dto;

import com.paylink.backend.features.wallet.domain.Wallet;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record WalletResponse(UUID id, String currency, BigDecimal availableBalance,
                             BigDecimal heldBalance, List<LedgerEntryResponse> entries) {
    public static WalletResponse from(Wallet wallet) {
        return new WalletResponse(wallet.getId(), wallet.getCurrency().getCurrencyCode(),
            wallet.getAvailableBalance(), wallet.getHeldBalance(),
            wallet.getEntries().stream().map(LedgerEntryResponse::from).toList());
    }
}
