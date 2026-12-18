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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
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
    @PreAuthorize("@ownership.canTopUpCustomer(#customerId, #request.method(), authentication)")
    public LedgerEntryResponse topUp(@PathVariable UUID customerId, @Valid @RequestBody TopUpRequest request,
                                     Authentication authentication) {
        String role = ActorIdentity.role(authentication);
        if (!request.method().equals("CARD") && !walletsRoleCanAcceptCash(role)) {
            throw new AccessDeniedException("Only staff can record cash wallet credits");
        }
        if (request.simulateFailure()) {
            if (!request.method().equals("CARD"))
                throw new IllegalArgumentException("Only card top-ups can be simulated as failed");
            throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED, "The simulated card payment was declined");
        }
        return responses.toResponse(wallets.topUp(customerId, request.amount(), request.reference(), request.method(),
            ActorIdentity.id(authentication), role));
    }

    private boolean walletsRoleCanAcceptCash(String role) {
        return role.equals("ADMIN") || role.equals("SUPPORT") || role.equals("AGENT");
    }
}
