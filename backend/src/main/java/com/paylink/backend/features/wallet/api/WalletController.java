package com.paylink.backend.features.wallet.api;

import com.paylink.backend.features.wallet.api.dto.LedgerEntryResponse;
import com.paylink.backend.features.wallet.api.dto.TopUpRequest;
import com.paylink.backend.features.wallet.api.dto.WalletResponse;
import com.paylink.backend.features.wallet.api.mapper.WalletResponseMapper;
import com.paylink.backend.features.wallet.application.WalletService;
import com.paylink.backend.shared.security.ActorIdentity;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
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
    private final WalletResponseMapper responses;

    public WalletController(WalletService wallets, WalletResponseMapper responses) {
        this.wallets = wallets;
        this.responses = responses;
    }

    @GetMapping("/{customerId}")
    @PreAuthorize("@ownership.canAccessCustomer(#customerId, authentication)")
    public WalletResponse getWallet(@PathVariable UUID customerId) {
        return responses.toResponse(wallets.getWallet(customerId));
    }

    @PostMapping("/{customerId}/top-ups")
    @PreAuthorize("@ownership.canTopUpCustomer(#customerId, authentication)")
    public LedgerEntryResponse topUp(@PathVariable UUID customerId, @Valid @RequestBody TopUpRequest request,
                                     Authentication authentication) {
        return responses.toResponse(wallets.topUp(customerId, request.amount(), request.reference(),
            ActorIdentity.id(authentication), ActorIdentity.role(authentication)));
    }
}
