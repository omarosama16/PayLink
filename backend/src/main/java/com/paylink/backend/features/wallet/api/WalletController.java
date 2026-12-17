package com.paylink.backend.features.wallet.api;

import com.paylink.backend.features.wallet.api.dto.TopUpRequest;
import com.paylink.backend.features.wallet.api.dto.LedgerEntryResponse;
import com.paylink.backend.features.wallet.api.dto.WalletResponse;
import com.paylink.backend.features.wallet.application.WalletService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/wallets")
public class WalletController {
    private final WalletService wallets;

    public WalletController(WalletService wallets) {
        this.wallets = wallets;
    }

    @GetMapping("/{customerId}")
    public WalletResponse getWallet(@PathVariable UUID customerId) {
        return WalletResponse.from(wallets.getWallet(customerId));
    }

    @PostMapping("/{customerId}/top-ups")
    public LedgerEntryResponse topUp(@PathVariable UUID customerId, @Valid @RequestBody TopUpRequest request) {
        return LedgerEntryResponse.from(wallets.topUp(customerId, request.amount(), request.reference()));
    }
}
