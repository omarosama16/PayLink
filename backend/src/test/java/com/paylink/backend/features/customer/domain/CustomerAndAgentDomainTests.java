package com.paylink.backend.features.customer.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CustomerAndAgentDomainTests {
    @Test
    void registersVerifiesBlocksAndUnblocksCustomers() {
        Customer customer = Customer.register("Sara Ali", " 01012345678 ");
        assertNotNull(customer.getId());
        assertEquals("Sara Ali", customer.getName());
        assertEquals("01012345678", customer.getPhone());
        assertEquals(VerificationLevel.BASIC, customer.getVerificationLevel());
        assertFalse(customer.isBlocked());
        assertFalse(customer.isBlockedAt(Instant.now()));

        customer.upgradeToVerified();
        assertEquals(VerificationLevel.VERIFIED, customer.getVerificationLevel());

        Instant future = Instant.now().plusSeconds(600);
        customer.blockUntil(future);
        assertTrue(customer.isBlocked());
        assertTrue(customer.isBlockedAt(Instant.now()));
        assertFalse(customer.isBlockedAt(future.plusSeconds(1)));

        customer.blockUntil(null);
        assertTrue(customer.isBlockedAt(future.plusSeconds(100)));

        customer.unblock();
        assertFalse(customer.isBlocked());
        assertNull(customer.getBlockedUntil());

        assertThrows(IllegalArgumentException.class, () -> Customer.register(" ", "010"));
        assertThrows(IllegalArgumentException.class, () -> Customer.register("Sara", ""));
        assertThrows(IllegalArgumentException.class,
            () -> customer.blockUntil(Instant.now().minusSeconds(10)));
    }

    @Test
    void registersAndReconstitutesAgents() {
        Agent agent = Agent.register("Shop One", "01099998888", " TERM-01 ");
        assertEquals("TERM-01", agent.getTerminalId());
        assertTrue(agent.isActive());

        Agent deactivated = Agent.reconstitute(agent, "TERM-01", false);
        assertFalse(deactivated.isActive());
        assertEquals(agent.getId(), deactivated.getId());

        Customer base = Customer.reconstitute(UUID.randomUUID(), "Mona", "01112223334", VerificationLevel.VERIFIED, false, null);
        Agent fromCustomer = Agent.reconstitute(base, "TERM-02", true);
        assertEquals(VerificationLevel.VERIFIED, fromCustomer.getVerificationLevel());

        assertThrows(IllegalArgumentException.class, () -> Agent.register("Shop", "0109", " "));
    }
}
