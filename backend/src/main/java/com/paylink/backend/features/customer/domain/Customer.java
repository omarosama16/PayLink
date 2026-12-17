package com.paylink.backend.features.customer.domain;

import java.time.Instant;
import java.util.UUID;

public class Customer {
    protected UUID id;
    protected String name;
    protected String phone;
    protected VerificationLevel verificationLevel;
    protected boolean blocked;
    protected Instant blockedUntil;

    public static Customer register(String name, String phone) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Customer name is required");
        String normalizedPhone = normalizePhone(phone);
        Customer customer = new Customer();
        customer.id = UUID.randomUUID();
        customer.name = name.trim();
        customer.phone = normalizedPhone;
        customer.verificationLevel = VerificationLevel.BASIC;
        return customer;
    }

    public static Customer reconstitute(
        UUID id,
        String name,
        String phone,
        VerificationLevel verificationLevel,
        boolean blocked,
        Instant blockedUntil
    ) {
        if (id == null || verificationLevel == null) throw new IllegalArgumentException("Customer id and verification level are required");
        Customer customer = register(name, phone);
        customer.id = id;
        customer.verificationLevel = verificationLevel;
        customer.blocked = blocked;
        customer.blockedUntil = blockedUntil;
        return customer;
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public VerificationLevel getVerificationLevel() { return verificationLevel; }
    public boolean isBlocked() { return blocked; }
    public Instant getBlockedUntil() { return blockedUntil; }

    public void upgradeToVerified() {
        verificationLevel = VerificationLevel.VERIFIED;
    }

    public void blockUntil(Instant expiry) {
        if (expiry != null && !expiry.isAfter(Instant.now())) throw new IllegalArgumentException("Block expiry must be in the future");
        blocked = true;
        blockedUntil = expiry;
    }

    public void unblock() {
        blocked = false;
        blockedUntil = null;
    }

    public boolean isBlockedAt(Instant now) {
        if (now == null) throw new IllegalArgumentException("Evaluation time is required");
        return blocked && (blockedUntil == null || blockedUntil.isAfter(now));
    }

    private static String normalizePhone(String phone) {
        if (phone == null || phone.isBlank()) throw new IllegalArgumentException("Customer phone is required");
        String normalized = phone.replaceAll("[\\s()-]", "");
        if (!normalized.matches("\\+?[0-9]{7,15}")) throw new IllegalArgumentException("Customer phone must contain 7 to 15 digits");
        return normalized;
    }
}
