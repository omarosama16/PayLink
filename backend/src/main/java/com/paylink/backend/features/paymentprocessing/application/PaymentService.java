package com.paylink.backend.features.paymentprocessing.application;

import com.paylink.backend.features.audit.application.AuditRecorder;
import com.paylink.backend.features.audit.domain.AuditLog;
import com.paylink.backend.features.agentcommission.application.CommissionCalculator;
import com.paylink.backend.features.notifications.application.PaymentOutcomeEvent;
import com.paylink.backend.features.billercatalog.domain.BillerService;
import com.paylink.backend.features.billerintegration.domain.BillerAdapter;
import com.paylink.backend.features.billerintegration.domain.BillerPaymentResult;
import com.paylink.backend.features.customer.domain.Customer;
import com.paylink.backend.features.customer.application.CustomerService;
import com.paylink.backend.features.fraudchecks.domain.FraudCheckHandler;
import com.paylink.backend.features.fraudchecks.domain.FraudCheckResult;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import com.paylink.backend.features.paymentprocessing.domain.PaymentState;
import com.paylink.backend.features.paymentprocessing.domain.PaymentTransition;
import com.paylink.backend.features.paymentprocessing.infrastructure.persistence.PaymentJpaRepository;
import com.paylink.backend.features.paymentprocessing.application.port.PaymentLockRepository;
import com.paylink.backend.features.paymentprocessing.infrastructure.persistence.PaymentMapper;
import com.paylink.backend.features.paymentprocessing.infrastructure.persistence.PaymentTransitionJpaRepository;
import com.paylink.backend.features.wallet.application.WalletService;
import com.paylink.backend.shared.exception.ResourceNotFoundException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.ResourceAccessException;

@Service
public class PaymentService implements PaymentOrchestrator {
    private final PaymentJpaRepository payments;
    private final PaymentTransitionJpaRepository transitions;
    private final PaymentMapper mapper;
    private final WalletService wallets;
    private final TransactionTemplate transactionTemplate;
    private final PaymentLockRepository paymentLocks;
    private final CustomerService customers;
    private final AuditRecorder audit;
    private final CommissionCalculator commissions;
    private final ApplicationEventPublisher events;

    public PaymentService(PaymentJpaRepository payments, PaymentTransitionJpaRepository transitions,
                          PaymentMapper mapper, WalletService wallets,
                          org.springframework.transaction.PlatformTransactionManager transactionManager,
                          PaymentLockRepository paymentLocks, CustomerService customers, AuditRecorder audit,
                          CommissionCalculator commissions, ApplicationEventPublisher events) {
        this.payments = payments;
        this.transitions = transitions;
        this.mapper = mapper;
        this.wallets = wallets;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.paymentLocks = paymentLocks;
        this.customers = customers;
        this.audit = audit;
        this.commissions = commissions;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public java.util.Optional<Payment> findExistingPayment(CreatePaymentCommand command) {
        if (command == null || command.idempotencyKey() == null || command.idempotencyKey().isBlank())
            return java.util.Optional.empty();
        return payments.findByIdempotencyKey(command.idempotencyKey().trim()).map(entity -> {
            if (!entity.getCustomerId().equals(command.customerId()) || !entity.getServiceId().equals(command.serviceId())
                || entity.getAmount().compareTo(command.amount()) != 0
                || !java.util.Objects.equals(entity.getAccountReference(), command.accountReference())
                || !java.util.Objects.equals(entity.getAccountFields(), command.fields()))
                throw new IllegalArgumentException("Idempotency key was already used for a different payment request");
            return load(entity);
        });
    }

    /** Load the payment and its full transition history by public reference. */
    @Transactional(readOnly = true)
    public Payment getPayment(String reference) {
        if (reference == null || reference.isBlank()) throw new IllegalArgumentException("Payment reference is required");
        return payments.findByReference(reference.trim()).map(this::load)
            .orElseThrow(() -> new ResourceNotFoundException("Payment not found: " + reference));
    }

    private Payment load(com.paylink.backend.features.paymentprocessing.infrastructure.persistence.PaymentEntity entity) {
        List<PaymentTransition> history = transitions.findAllByPaymentIdOrderByOccurredAt(entity.getId()).stream()
            .map(mapper::toDomain).toList();
        return mapper.toDomain(entity, history);
    }

    @Transactional
    public Payment initiatePayment(Customer customer, BillerService service, UUID walletId, BigDecimal amount,
                                   BigDecimal fee, String idempotencyKey, UUID agentId) {
        return initiatePayment(customer, service, walletId, amount, fee, idempotencyKey, agentId, null, Map.of());
    }

    @Transactional
    public Payment initiatePayment(Customer customer, BillerService service, UUID walletId, BigDecimal amount,
                                   BigDecimal fee, String idempotencyKey, UUID agentId, String accountReference,
                                   Map<String, String> accountFields) {
        if (customer == null || customer.getId() == null || service == null || service.id() == null || walletId == null)
            throw new IllegalArgumentException("Customer, service, and wallet are required");
        if (!service.active()) throw new IllegalStateException("Service is inactive");
        if (amount == null || amount.compareTo(service.minAmount()) < 0 || amount.compareTo(service.maxAmount()) > 0)
            throw new IllegalArgumentException("Payment amount is outside the service limits");
        if (idempotencyKey == null || idempotencyKey.isBlank()) throw new IllegalArgumentException("Idempotency key is required");
        String key = idempotencyKey.trim();
        acquireIdempotencyLock(key);
        var existing = payments.findByIdempotencyKey(key);
        if (existing.isPresent()) {
            var row = existing.get();
            if (!row.getCustomerId().equals(customer.getId()) || !row.getServiceId().equals(service.id())
                || row.getAmount().compareTo(amount) != 0
                || !java.util.Objects.equals(row.getAccountReference(), accountReference)
                || !java.util.Objects.equals(row.getAccountFields(), accountFields))
                throw new IllegalArgumentException("Idempotency key was already used for a different payment request");
            return load(row);
        }
        Instant now = Instant.now();
        Payment payment = Payment.initiate(UUID.randomUUID(), "PL-" + UUID.randomUUID(), key, amount, fee,
            accountReference, accountFields, now);
        payments.save(mapper.toEntity(payment, customer.getId(), walletId, service.id(), agentId));
        return payment;
    }

    public Payment processPayment(String reference, Customer customer,
                                  FraudCheckHandler fraudChecks, BillerAdapter adapter) {
        if (customer == null || fraudChecks == null || adapter == null)
            throw new IllegalArgumentException("Customer, fraud checks, and biller adapter are required");
        Preparation preparation = transactionTemplate.execute(status -> preparePayment(reference, customer, fraudChecks));
        if (preparation == null || !preparation.callBiller()) return preparation == null ? null : preparation.payment();
        Payment prepared = preparation.payment();
        BillerPaymentResult result;
        try {
            result = adapter.payBill(prepared);
        } catch (ResourceAccessException timeoutOrConnectionFailure) {
            return markUnknown(reference);
        } catch (RuntimeException uncertainBillerFailure) {
            // Once a request may have reached the provider, keep the hold until status is confirmed.
            return markUnknown(reference);
        }
        if (result == null || result.state() == null) return markUnknown(reference);
        return switch (result.state()) {
            case Completed, Failed -> resolveBillerOutcome(reference, result.state(), result.message());
            case Unknown -> markUnknown(reference);
            default -> throw new IllegalStateException("Biller returned an invalid payment state: " + result.state());
        };
    }

    public Payment createAndProcessPayment(CreatePaymentCommand command, Customer customer,
                                           BillerService service, UUID walletId, BigDecimal fee, UUID agentId,
                                           FraudCheckHandler fraudChecks, BillerAdapter adapter) {
        return createAndProcessPayment(command, customer, service, walletId, fee, agentId, fraudChecks, adapter,
            command == null ? null : command.accountReference(), command == null ? Map.of() : command.fields());
    }

    public Payment createAndProcessPayment(CreatePaymentCommand command, Customer customer,
                                           BillerService service, UUID walletId, BigDecimal fee, UUID agentId,
                                           FraudCheckHandler fraudChecks, BillerAdapter adapter,
                                           String accountReference, Map<String, String> accountFields) {
        if (command == null || customer == null || service == null || fraudChecks == null || adapter == null
            || accountReference == null || accountReference.isBlank())
            throw new IllegalArgumentException("Payment request and resolved payment dependencies are required");
        if (!customer.getId().equals(command.customerId()) || !service.id().equals(command.serviceId()))
            throw new IllegalArgumentException("Resolved customer or service does not match the request");
        for (String field : service.requiredFields()) {
            if (accountFields.get(field) == null || accountFields.get(field).isBlank())
                throw new IllegalArgumentException("Required account field is missing: " + field);
        }
        Payment payment = transactionTemplate.execute(status -> initiatePayment(customer, service, walletId,
            command.amount(), fee, command.idempotencyKey(), agentId, accountReference, accountFields));
        if (payment.getCurrentState() == PaymentState.Initiated)
            return processPayment(payment.getReference(), customer, fraudChecks, adapter);
        return payment;
    }

    private Preparation preparePayment(String reference, Customer customer, FraudCheckHandler fraudChecks) {
        var entity = payments.findByReferenceForUpdate(reference)
            .orElseThrow(() -> new ResourceNotFoundException("Payment not found: " + reference));
        Payment payment = load(entity);
        if (payment.getCurrentState() != PaymentState.Initiated) return new Preparation(payment, false);
        if (!entity.getCustomerId().equals(customer.getId())) throw new IllegalArgumentException("Payment customer does not match");
        var wallet = wallets.getWallet(customer.getId());
        FraudCheckResult result = fraudChecks.check(payment, customer, wallet);
        if (!result.allowed()) {
            if (result.accountBlockDuration() != null)
                customers.blockForVelocity(customer.getId(), Instant.now().plus(result.accountBlockDuration()));
            PaymentTransition rejected = payment.reject(result.reason());
            persistTransition(entity.getId(), rejected);
            entity.update(payment);
            return new Preparation(payment, false);
        }
        if (wallet.getAvailableBalance().compareTo(payment.getTotalAmount()) < 0) {
            PaymentTransition rejected = payment.reject("Insufficient wallet balance");
            persistTransition(entity.getId(), rejected);
            entity.update(payment);
            return new Preparation(payment, false);
        }
        wallets.hold(customer.getId(), payment.getTotalAmount(), payment.getReference());
        persistTransition(entity.getId(), payment.holdFunds());
        persistTransition(entity.getId(), payment.sendToBiller());
        entity.update(payment);
        return new Preparation(payment, true);
    }

    private record Preparation(Payment payment, boolean callBiller) {}

    /** Apply biller outcomes idempotently and capture/release the corresponding hold. */
    @Override
    public Payment handlePaymentCallback(String paymentReference, PaymentState state) {
        return resolveBillerOutcome(paymentReference, state, null);
    }

    @Override
    public Payment handlePaymentCallback(String paymentReference, PaymentState state, String reason) {
        return resolveBillerOutcome(paymentReference, state, reason);
    }

    public Payment resolveBillerOutcome(String paymentReference, PaymentState outcome, String reason) {
        Payment payment = transactionTemplate.execute(status -> applyBillerOutcome(paymentReference, outcome, reason));
        if (payment != null && payment.getCurrentState() == PaymentState.Completed)
            events.publishEvent(new PaymentOutcomeEvent(payment, true));
        else if (payment != null && payment.getCurrentState() == PaymentState.Refunded)
            events.publishEvent(new PaymentOutcomeEvent(payment, false));
        return payment;
    }

    private Payment applyBillerOutcome(String paymentReference, PaymentState outcome, String reason) {
        if (paymentReference == null || paymentReference.isBlank())
            throw new IllegalArgumentException("Payment reference is required");
        var entity = payments.findByReferenceForUpdate(paymentReference.trim())
            .orElseThrow(() -> new ResourceNotFoundException("Payment not found: " + paymentReference));
        Payment payment = load(entity);
        if ((payment.getCurrentState() == PaymentState.Completed && outcome == PaymentState.Completed)
            || (payment.getCurrentState() == PaymentState.Refunded && outcome == PaymentState.Failed)) {
            audit.record(new AuditLog(UUID.randomUUID(), null, "SYSTEM", "DUPLICATE_BILLER_CALLBACK_IGNORED",
                "Payment", entity.getId(), "Duplicate " + outcome + " callback for " + paymentReference, Instant.now()));
            return payment;
        }
        if (outcome == PaymentState.Completed) {
            PaymentTransition transition = payment.confirm();
            if (transition == null) return payment;
            wallets.captureHold(entity.getCustomerId(), payment.getTotalAmount(), payment.getReference());
            persistTransition(entity.getId(), transition);
            if (payment.getFee().signum() > 0) wallets.recordFeeIncome(payment.getFee(), payment.getReference());
            commissions.creditOnCompletion(payment, entity.getAgentId());
        } else if (outcome == PaymentState.Failed) {
            PaymentTransition failed = payment.fail(reason == null || reason.isBlank() ? "Biller refused the payment" : reason);
            if (failed == null) return payment;
            wallets.releaseHold(entity.getCustomerId(), payment.getTotalAmount(), payment.getReference());
            persistTransition(entity.getId(), failed);
            PaymentTransition refunded = payment.refund();
            persistTransition(entity.getId(), refunded);
        } else {
            throw new IllegalArgumentException("Biller outcome must be Completed or Failed");
        }
        entity.update(payment);
        return load(entity);
    }

    public Payment markUnknown(String paymentReference) {
        return transactionTemplate.execute(status -> markUnknownInTransaction(paymentReference));
    }

    private Payment markUnknownInTransaction(String paymentReference) {
        if (paymentReference == null || paymentReference.isBlank())
            throw new IllegalArgumentException("Payment reference is required");
        var entity = payments.findByReferenceForUpdate(paymentReference.trim())
            .orElseThrow(() -> new ResourceNotFoundException("Payment not found: " + paymentReference));
        Payment payment = load(entity);
        PaymentTransition transition = payment.markUnknown();
        if (transition == null) {
            audit.record(new AuditLog(UUID.randomUUID(), null, "SYSTEM", "DUPLICATE_TIMEOUT_IGNORED",
                "Payment", entity.getId(), "Repeated timeout for " + paymentReference, Instant.now()));
            return payment;
        }
        persistTransition(entity.getId(), transition);
        entity.update(payment);
        return load(entity);
    }

    public Payment retryUnknown(String paymentReference, BillerAdapter adapter) {
        if (adapter == null) throw new IllegalArgumentException("Biller adapter is required");
        Payment payment = getPayment(paymentReference);
        if (payment.getCurrentState() != PaymentState.Unknown) return payment;
        PaymentState result = adapter.queryStatus(payment.getReference());
        if (result == PaymentState.Completed || result == PaymentState.Failed)
            return resolveBillerOutcome(paymentReference, result, result == PaymentState.Failed ? "Biller confirmed failure" : null);
        return payment;
    }

    private void persistTransition(java.util.UUID paymentId, PaymentTransition transition) {
        transitions.save(mapper.toEntity(transition, paymentId));
    }

    private void acquireIdempotencyLock(String key) {
        paymentLocks.acquireIdempotencyLock(key);
    }
}
