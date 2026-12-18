package com.paylink.backend.features.wallet.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class WalletTests {
    @Test
    void derivesAvailableAndHeldBalancesFromLedgerEntries() {
        Wallet wallet = new Wallet(UUID.randomUUID(), List.of());
        assertNotNull(wallet.getId());
        assertEquals("EGP", wallet.getCurrency().getCurrencyCode());

        wallet.topUp(new BigDecimal("100.00"), "top-up-1");
        wallet.hold(new BigDecimal("70.00"), "payment-1");

        assertEquals(new BigDecimal("30.00"), wallet.getAvailableBalance());
        assertEquals(new BigDecimal("70.00"), wallet.getHeldBalance());
        assertEquals(2, wallet.getEntries().size());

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
        assertThrows(IllegalStateException.class,
            () -> wallet.captureHold(new BigDecimal("20.00"), "payment-2"));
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

    @Test
    void supportsRefundCommissionAndPlatformFeeIncomeReversals() {
        Wallet customerWallet = new Wallet();
        customerWallet.refund(new BigDecimal("25.00"), "refund-1");
        assertEquals(new BigDecimal("25.00"), customerWallet.getAvailableBalance());

        Wallet agentWallet = new Wallet();
        agentWallet.creditCommission(new BigDecimal("10.00"), "comm-1");
        assertEquals(new BigDecimal("10.00"), agentWallet.getAvailableBalance());
        agentWallet.reverseCommission(new BigDecimal("4.00"), "comm-rev-1");
        assertEquals(new BigDecimal("6.00"), agentWallet.getAvailableBalance());
        assertThrows(IllegalStateException.class,
            () -> agentWallet.reverseCommission(new BigDecimal("7.00"), "comm-rev-2"));

        Wallet revenueWallet = new Wallet();
        revenueWallet.recordFeeIncome(new BigDecimal("5.00"), "fee-1");
        revenueWallet.reverseFeeIncome(new BigDecimal("2.50"), "fee-rev-1");
        assertEquals(new BigDecimal("2.50"), revenueWallet.getAvailableBalance());

        assertThrows(IllegalArgumentException.class, () -> customerWallet.topUp(BigDecimal.ZERO, "bad"));
        assertThrows(IllegalArgumentException.class, () -> customerWallet.topUp(BigDecimal.ONE, " "));
        assertThrows(IllegalArgumentException.class, () -> new Wallet(null, List.of()));
    }
}
