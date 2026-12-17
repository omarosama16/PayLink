package com.paylink.backend.features.wallet.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class WalletTests {
    @Test
    void derivesAvailableAndHeldBalancesFromLedgerEntries() {
        Wallet wallet = new Wallet(UUID.randomUUID(), java.util.List.of());
        wallet.topUp(new BigDecimal("100.00"), "top-up-1");
        wallet.hold(new BigDecimal("70.00"), "payment-1");

        assertEquals(new BigDecimal("30.00"), wallet.getAvailableBalance());
        assertEquals(new BigDecimal("70.00"), wallet.getHeldBalance());

        wallet.releaseHold(new BigDecimal("70.00"), "payment-1");
        assertEquals(new BigDecimal("100.00"), wallet.getAvailableBalance());
        assertEquals(new BigDecimal("0.00"), wallet.getHeldBalance());
    }

    @Test
    void capturedHoldIsRemovedFromHeldFundsAndCannotBeReleasedAgain() {
        Wallet wallet = new Wallet();
        wallet.topUp(new BigDecimal("50.00"), "top-up-2");
        wallet.hold(new BigDecimal("20.00"), "payment-2");
        wallet.captureHold(new BigDecimal("20.00"), "payment-2");

        assertEquals(new BigDecimal("30.00"), wallet.getAvailableBalance());
        assertEquals(new BigDecimal("0.00"), wallet.getHeldBalance());
        assertThrows(IllegalStateException.class,
            () -> wallet.releaseHold(new BigDecimal("20.00"), "payment-2"));
    }

    @Test
    void refusesOverdraftAndDuplicatePaymentHold() {
        Wallet wallet = new Wallet();
        wallet.topUp(new BigDecimal("10.00"), "top-up-3");
        wallet.hold(new BigDecimal("10.00"), "payment-3");

        assertThrows(IllegalStateException.class,
            () -> wallet.hold(new BigDecimal("1.00"), "payment-4"));
        assertThrows(IllegalStateException.class,
            () -> wallet.hold(new BigDecimal("10.00"), "payment-3"));
        assertEquals(new BigDecimal("0.00"), wallet.getAvailableBalance());
    }
}
