package com.paylink.backend.features.customer.domain;

import java.time.Instant;
import java.util.UUID;

public class Customer {
    private UUID id;
    private String name;
    private String phone;
    private VerificationLevel verificationLevel;
    private boolean blocked;
    private Instant blockedUntil;

    /** TODO: Construct a new BASIC, unblocked customer with a normalized unique phone number. */
    public static Customer register(String name, String phone) {
        throw new UnsupportedOperationException("TODO: register customer");
    }

    /** TODO: Restore persisted customer state without applying new-registration defaults. */
    public static Customer reconstitute(
        UUID id,
        String name,
        String phone,
        VerificationLevel verificationLevel,
        boolean blocked,
        Instant blockedUntil
    ) {
        throw new UnsupportedOperationException("TODO: reconstitute customer");
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public VerificationLevel getVerificationLevel() { return verificationLevel; }
    public boolean isBlocked() { return blocked; }

    /** TODO: Upgrade BASIC to VERIFIED; do not lower an existing verification level. */
    public void upgradeToVerified() {
        throw new UnsupportedOperationException("TODO: upgrade customer verification");
    }

    /** TODO: Apply a support or temporary velocity block with its expiry. */
    public void blockUntil(Instant expiry) {
        throw new UnsupportedOperationException("TODO: block customer");
    }

    /** TODO: Clear a block after support unblocks the customer or its expiry has passed. */
    public void unblock() {
        throw new UnsupportedOperationException("TODO: unblock customer");
    }

    /** TODO: Treat an expired temporary block as inactive without mutating persisted history. */
    public boolean isBlockedAt(Instant now) {
        throw new UnsupportedOperationException("TODO: evaluate customer block expiry");
    }
}
