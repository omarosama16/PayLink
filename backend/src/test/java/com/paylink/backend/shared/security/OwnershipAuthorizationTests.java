package com.paylink.backend.shared.security;

import com.paylink.backend.features.customer.infrastructure.persistence.AgentJpaRepository;
import com.paylink.backend.features.customer.infrastructure.persistence.CustomerEntity;
import com.paylink.backend.features.customer.infrastructure.persistence.CustomerJpaRepository;
import com.paylink.backend.features.paymentprocessing.infrastructure.persistence.PaymentEntity;
import com.paylink.backend.features.paymentprocessing.infrastructure.persistence.PaymentJpaRepository;
import com.paylink.backend.features.refund.infrastructure.persistence.RefundJpaRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OwnershipAuthorizationTests {
    private final CustomerJpaRepository customers = mock(CustomerJpaRepository.class);
    private final PaymentJpaRepository payments = mock(PaymentJpaRepository.class);
    private final AgentJpaRepository agents = mock(AgentJpaRepository.class);
    private final RefundJpaRepository refunds = mock(RefundJpaRepository.class);
    private final OwnershipAuthorization ownership = new OwnershipAuthorization(customers, payments, agents, refunds);

    @Test
    void customerCanReadOwnWalletButNotAnotherCustomersWallet() {
        UUID ownId = UUID.randomUUID();
        UUID otherId = UUID.randomUUID();
        when(customers.findByPhone("+201000000001")).thenReturn(Optional.of(customer(ownId)));
        var authentication = authenticated("+201000000001", "ROLE_CUSTOMER");

        assertTrue(ownership.canAccessCustomer(ownId, authentication));
        assertFalse(ownership.canAccessCustomer(otherId, authentication));
    }

    @Test
    void customerCanCreateOwnPaymentsButCannotImpersonateAnAgent() {
        UUID ownId = UUID.randomUUID();
        when(customers.findByPhone("+201000000001")).thenReturn(Optional.of(customer(ownId)));
        var authentication = authenticated("+201000000001", "ROLE_CUSTOMER");

        assertTrue(ownership.canCreatePayment(ownId, null, authentication));
        assertFalse(ownership.canCreatePayment(ownId, "OTHER-TERMINAL", authentication));
    }

    @Test
    void adminCanAccessAnyCustomer() {
        assertTrue(ownership.canAccessCustomer(UUID.randomUUID(), authenticated("admin", "ROLE_ADMIN")));
    }

    private CustomerEntity customer(UUID id) {
        return new CustomerEntity(id, "Customer", "+201000000001", null, false, null, null);
    }

    private UsernamePasswordAuthenticationToken authenticated(String username, String role) {
        return new UsernamePasswordAuthenticationToken(username, "", java.util.List.of(new SimpleGrantedAuthority(role)));
    }
}
