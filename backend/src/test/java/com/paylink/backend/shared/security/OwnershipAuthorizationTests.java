package com.paylink.backend.shared.security;

import com.paylink.backend.features.customer.infrastructure.persistence.AgentJpaRepository;
import com.paylink.backend.features.customer.infrastructure.persistence.AgentEntity;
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

    @Test
    void customerCanOnlyTopUpOwnWalletByCard() {
        UUID ownId = UUID.randomUUID();
        UUID otherId = UUID.randomUUID();
        when(customers.existsById(ownId)).thenReturn(true);
        when(customers.existsById(otherId)).thenReturn(true);
        when(customers.findByPhone("+201000000001")).thenReturn(Optional.of(customer(ownId)));
        var authentication = authenticated("+201000000001", "ROLE_CUSTOMER");

        assertTrue(ownership.canTopUpCustomer(ownId, "CARD", authentication));
        assertFalse(ownership.canTopUpCustomer(otherId, "CARD", authentication));
        assertFalse(ownership.canTopUpCustomer(ownId, "CASH", authentication));
    }

    @Test
    void activeAgentCanTopUpCustomerByCashButNotCard() {
        UUID agentId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        when(customers.findByPhone("+201000000001")).thenReturn(Optional.of(customer(agentId)));
        when(agents.findById(agentId)).thenReturn(Optional.of(new AgentEntity(agentId, "TERM-1", true, java.time.Instant.now())));
        when(customers.existsById(customerId)).thenReturn(true);
        var authentication = authenticated("+201000000001", "ROLE_AGENT");

        assertTrue(ownership.canTopUpCustomer(customerId, "CASH", authentication));
        assertFalse(ownership.canTopUpCustomer(customerId, "CARD", authentication));
        assertFalse(ownership.canTopUpCustomer(agentId, "CASH", authentication));
        assertTrue(ownership.canLookupCustomer(authentication));
    }

    @Test
    void inactiveAgentCannotTopUpOrLookUpCustomers() {
        UUID agentId = UUID.randomUUID();
        when(customers.findByPhone("+201000000001")).thenReturn(Optional.of(customer(agentId)));
        when(agents.findById(agentId)).thenReturn(Optional.of(new AgentEntity(agentId, "TERM-1", false, java.time.Instant.now())));

        var authentication = authenticated("+201000000001", "ROLE_AGENT");
        assertFalse(ownership.canTopUpCustomer(UUID.randomUUID(), "CASH", authentication));
        assertFalse(ownership.canLookupCustomer(authentication));
    }

    @Test
    void supportCanLookUpCustomersButCannotTopUpTheirWallets() {
        var authentication = authenticated("support", "ROLE_SUPPORT");
        UUID customerId = UUID.randomUUID();

        when(customers.existsById(customerId)).thenReturn(true);
        assertFalse(ownership.canTopUpCustomer(customerId, "CASH", authentication));
        assertFalse(ownership.canTopUpCustomer(customerId, "CARD", authentication));
        assertTrue(ownership.canLookupCustomer(authentication));
    }

    @Test
    void adminCanManageWalletDataButCannotTopUpAnotherCustomersWallet() {
        UUID customerId = UUID.randomUUID();
        when(customers.existsById(customerId)).thenReturn(true);
        var authentication = authenticated("admin", "ROLE_ADMIN");

        assertTrue(ownership.canAccessCustomer(customerId, authentication));
        assertFalse(ownership.canTopUpCustomer(customerId, "CARD", authentication));
        assertFalse(ownership.canTopUpCustomer(customerId, "CASH", authentication));
    }

    @Test
    void customerCannotLookUpOtherCustomers() {
        when(customers.findByPhone("+201000000001")).thenReturn(Optional.of(customer(UUID.randomUUID())));

        assertFalse(ownership.canLookupCustomer(authenticated("+201000000001", "ROLE_CUSTOMER")));
    }

    private CustomerEntity customer(UUID id) {
        return new CustomerEntity(id, "Customer", "+201000000001", null, false, null, null);
    }

    private UsernamePasswordAuthenticationToken authenticated(String username, String role) {
        return new UsernamePasswordAuthenticationToken(username, "", java.util.List.of(new SimpleGrantedAuthority(role)));
    }
}
