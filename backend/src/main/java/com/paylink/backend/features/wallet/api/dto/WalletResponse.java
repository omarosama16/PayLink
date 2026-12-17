package com.paylink.backend.features.wallet.api.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record WalletResponse(UUID id, String currency, BigDecimal availableBalance,
                             BigDecimal heldBalance, List<LedgerEntryResponse> entries) {
}
