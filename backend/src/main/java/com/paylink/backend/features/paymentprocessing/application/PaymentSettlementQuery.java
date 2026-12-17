package com.paylink.backend.features.paymentprocessing.application;

import com.paylink.backend.features.paymentprocessing.domain.Payment;
import java.util.List;

/** Read-only query contract owned by Payment Processing for reconciliation. */
public interface PaymentSettlementQuery {
    List<Payment> findPaymentsForSettlement(String billerCode);
}
