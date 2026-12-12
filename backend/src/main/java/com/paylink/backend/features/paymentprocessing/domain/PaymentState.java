package com.paylink.backend.features.paymentprocessing.domain;

public enum PaymentState {
    /** Request accepted; no wallet funds have been held yet. */
    Initiated,
    /** Wallet funds are reserved while the biller is called or queried. */
    FundsHeld,
    /** Request was sent to the biller and awaits a definitive outcome. */
    SentToBiller,
    /** Biller confirmed success; terminal state. */
    Completed,
    /** Biller confirmed failure; release/refund workflow follows. */
    Failed,
    /** Biller outcome is uncertain; keep funds held until resolution. */
    Unknown,
    /** Request was rejected before biller processing. */
    Rejected,
    /** Held or captured funds were returned after confirmed failure/refund. */
    Refunded
}
