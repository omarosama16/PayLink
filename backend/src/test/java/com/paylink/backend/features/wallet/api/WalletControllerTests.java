package com.paylink.backend.features.wallet.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.paylink.backend.features.wallet.api.dto.TopUpRequest;
import com.paylink.backend.features.wallet.api.mapper.WalletResponseMapper;
import com.paylink.backend.features.wallet.application.WalletService;
import com.paylink.backend.features.wallet.domain.LedgerEntry;
import com.paylink.backend.features.wallet.domain.LedgerEntryType;
import com.paylink.backend.shared.security.ActorIdentity;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.server.ResponseStatusException;
import static org.mockito.Mockito.when;

class WalletControllerTests {
    private final WalletService wallets = mock(WalletService.class);
    private final WalletResponseMapper responses = mock(WalletResponseMapper.class);
    private final WalletController controller = new WalletController(wallets, responses);

    @Test
    void declinedCardSimulationDoesNotCreateLedgerCredit() {
        UUID customerId = UUID.randomUUID();
        var request = new TopUpRequest(new BigDecimal("500.00"), "card-test-1", "CARD", true);
        var customer = authenticated("+201000000001", "ROLE_CUSTOMER");

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
            () -> controller.topUp(customerId, request, customer));

        assertEquals(HttpStatus.PAYMENT_REQUIRED, exception.getStatusCode());
        verify(wallets, never()).topUp(customerId, request.amount(), request.reference(), request.method(),
            UUID.nameUUIDFromBytes("+201000000001".getBytes(java.nio.charset.StandardCharsets.UTF_8)), "CUSTOMER");
    }

    @Test
    void cashTopUpCannotBeMarkedAsCardFailure() {
        var request = new TopUpRequest(new BigDecimal("500.00"), "cash-test-1", "CASH", true);
        var support = authenticated("support", "ROLE_SUPPORT");

        assertThrows(IllegalArgumentException.class,
            () -> controller.topUp(UUID.randomUUID(), request, support));
        verify(wallets, never()).topUp(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.any());
    }

    @Test
    void activeAgentCanRecordCashTopUpForACustomer() {
        UUID customerId = UUID.randomUUID();
        BigDecimal amount = new BigDecimal("25.00");
        String reference = "agent-cash-1";
        var request = new TopUpRequest(amount, reference, "CASH");
        var agent = authenticated("+201000000004", "ROLE_AGENT");
        UUID agentId = ActorIdentity.id(agent);
        var entry = new LedgerEntry(UUID.randomUUID(), LedgerEntryType.TOP_UP, amount, reference, Instant.now());
        when(wallets.topUp(customerId, amount, reference, "CASH", agentId, "AGENT")).thenReturn(entry);

        controller.topUp(customerId, request, agent);

        verify(wallets).topUp(customerId, amount, reference, "CASH", agentId, "AGENT");
    }

    @Test
    void customerCannotRecordCashTopUp() {
        var request = new TopUpRequest(new BigDecimal("25.00"), "customer-cash-1", "CASH");
        var customer = authenticated("+201000000001", "ROLE_CUSTOMER");

        assertThrows(org.springframework.security.access.AccessDeniedException.class,
            () -> controller.topUp(UUID.randomUUID(), request, customer));
        verify(wallets, never()).topUp(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.any());
    }

    private UsernamePasswordAuthenticationToken authenticated(String username, String role) {
        return new UsernamePasswordAuthenticationToken(username, "",
            List.of(new SimpleGrantedAuthority(role)));
    }
}
