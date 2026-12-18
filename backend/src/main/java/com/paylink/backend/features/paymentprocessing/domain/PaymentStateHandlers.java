package com.paylink.backend.features.paymentprocessing.domain;

import java.util.EnumMap;
import java.util.Map;

/** State pattern registry enforcing the canonical payment life cycle transitions. */
public final class PaymentStateHandlers {
    private static final Map<PaymentState, PaymentStateHandler> HANDLERS = new EnumMap<>(PaymentState.class);

    static {
        HANDLERS.put(PaymentState.Initiated, new InitiatedStateHandler());
        HANDLERS.put(PaymentState.FundsHeld, new FundsHeldStateHandler());
        HANDLERS.put(PaymentState.SentToBiller, new SentToBillerStateHandler());
        HANDLERS.put(PaymentState.Completed, new CompletedStateHandler());
        HANDLERS.put(PaymentState.Failed, new FailedStateHandler());
        HANDLERS.put(PaymentState.Unknown, new UnknownStateHandler());
        HANDLERS.put(PaymentState.Rejected, new RejectedStateHandler());
        HANDLERS.put(PaymentState.Refunded, new RefundedStateHandler());
    }

    private PaymentStateHandlers() {}

    public static PaymentStateHandler forState(PaymentState state) {
        PaymentStateHandler handler = HANDLERS.get(state);
        if (handler == null) throw new IllegalStateException("No handler registered for state: " + state);
        return handler;
    }

    private abstract static class BaseStateHandler implements PaymentStateHandler {
        @Override public PaymentTransition holdFunds(Payment payment) { throw invalid(payment, PaymentState.FundsHeld); }
        @Override public PaymentTransition sendToBiller(Payment payment) { throw invalid(payment, PaymentState.SentToBiller); }
        @Override public PaymentTransition confirm(Payment payment) { throw invalid(payment, PaymentState.Completed); }
        @Override public PaymentTransition fail(Payment payment) { return fail(payment, "Biller refused the payment"); }
        @Override public PaymentTransition fail(Payment payment, String reason) { throw invalid(payment, PaymentState.Failed); }
        @Override public PaymentTransition markUnknown(Payment payment) { throw invalid(payment, PaymentState.Unknown); }
        @Override public PaymentTransition reject(Payment payment) { return reject(payment, "Payment rejected"); }
        @Override public PaymentTransition reject(Payment payment, String reason) { throw invalid(payment, PaymentState.Rejected); }
        @Override public PaymentTransition refund(Payment payment) { throw invalid(payment, PaymentState.Refunded); }

        protected IllegalStateException invalid(Payment payment, PaymentState target) {
            return new IllegalStateException("Cannot transition payment from " + payment.getCurrentState() + " to " + target);
        }
    }

    private static final class InitiatedStateHandler extends BaseStateHandler {
        @Override public PaymentTransition holdFunds(Payment payment) {
            return payment.recordTransition(PaymentState.FundsHeld, "funds-held");
        }

        @Override public PaymentTransition reject(Payment payment, String reason) {
            payment.assignOutcomeReason(reason);
            return payment.recordTransition(PaymentState.Rejected, "payment-rejected");
        }
    }

    private static final class FundsHeldStateHandler extends BaseStateHandler {
        @Override public PaymentTransition sendToBiller(Payment payment) {
            return payment.recordTransition(PaymentState.SentToBiller, "sent-to-biller");
        }
    }

    private static final class SentToBillerStateHandler extends BaseStateHandler {
        @Override public PaymentTransition confirm(Payment payment) {
            return payment.recordTransition(PaymentState.Completed, "biller-confirmed");
        }

        @Override public PaymentTransition fail(Payment payment, String reason) {
            payment.assignOutcomeReason(reason);
            return payment.recordTransition(PaymentState.Failed, "biller-refused");
        }

        @Override public PaymentTransition markUnknown(Payment payment) {
            return payment.recordTransition(PaymentState.Unknown, "biller-timeout");
        }
    }

    private static final class UnknownStateHandler extends BaseStateHandler {
        @Override public PaymentTransition confirm(Payment payment) {
            return payment.recordTransition(PaymentState.Completed, "biller-confirmed");
        }

        @Override public PaymentTransition fail(Payment payment, String reason) {
            payment.assignOutcomeReason(reason);
            return payment.recordTransition(PaymentState.Failed, "biller-refused");
        }

        @Override public PaymentTransition markUnknown(Payment payment) { return null; }
    }

    private static final class CompletedStateHandler extends BaseStateHandler {
        @Override public PaymentTransition confirm(Payment payment) { return null; }
    }

    private static final class FailedStateHandler extends BaseStateHandler {
        @Override public PaymentTransition fail(Payment payment, String reason) { return null; }

        @Override public PaymentTransition refund(Payment payment) {
            return payment.recordTransition(PaymentState.Refunded, "failed-payment-hold-released");
        }
    }

    private static final class RejectedStateHandler extends BaseStateHandler {
        @Override public PaymentTransition reject(Payment payment, String reason) { return null; }
    }

    private static final class RefundedStateHandler extends BaseStateHandler {
        @Override public PaymentTransition refund(Payment payment) { return null; }
    }
}
