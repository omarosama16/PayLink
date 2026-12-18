package com.paylink.backend.shared.security;

import com.paylink.backend.features.customer.infrastructure.persistence.CustomerJpaRepository;
import com.paylink.backend.features.paymentprocessing.infrastructure.persistence.PaymentJpaRepository;
import com.paylink.backend.features.customer.infrastructure.persistence.AgentJpaRepository;
import com.paylink.backend.features.refund.infrastructure.persistence.RefundJpaRepository;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component("ownership")
public class OwnershipAuthorization {
    private final CustomerJpaRepository customers;
    private final PaymentJpaRepository payments;
    private final AgentJpaRepository agents;
    private final RefundJpaRepository refunds;

    public OwnershipAuthorization(CustomerJpaRepository customers, PaymentJpaRepository payments,
        AgentJpaRepository agents, RefundJpaRepository refunds) {
        this.customers = customers;
        this.payments = payments;
        this.agents = agents;
        this.refunds = refunds;
    }

    public boolean canAccessCustomer(UUID customerId, Authentication authentication) {
        if (hasRole(authentication, "ADMIN") || hasRole(authentication, "SUPPORT")) return true;
        return customers.findByPhone(authentication.getName())
            .map(customer -> customer.getId().equals(customerId)).orElse(false);
    }

    public boolean canTopUpCustomer(UUID customerId, String method, Authentication authentication) {
        if (customerId == null || !customers.existsById(customerId)) return false;
        if ("CARD".equals(method) && hasRole(authentication, "CUSTOMER"))
            return canAccessCustomer(customerId, authentication);
        if ("CASH".equals(method) && isActiveAgent(authentication))
            return customers.findByPhone(authentication.getName())
                .map(agent -> !agent.getId().equals(customerId)).orElse(false);
        return false;
    }

    public boolean canLookupCustomer(Authentication authentication) {
        return isStaff(authentication) || isActiveAgent(authentication);
    }

    public boolean isActiveAgent(Authentication authentication) {
        return hasRole(authentication, "AGENT") && customers.findByPhone(authentication.getName())
            .flatMap(customer -> agents.findById(customer.getId()))
            .filter(agent -> agent.isActive()).isPresent();
    }

    public boolean canAccessPayment(String reference, Authentication authentication) {
        if (hasRole(authentication, "ADMIN") || hasRole(authentication, "SUPPORT")) return true;
        return payments.findByReference(reference).flatMap(payment -> customers.findByPhone(authentication.getName())
            .map(customer -> customer.getId().equals(payment.getCustomerId())
                || (hasRole(authentication, "AGENT") && customer.getId().equals(payment.getAgentId())))).orElse(false);
    }

    public boolean canAccessPayment(UUID paymentId, UUID customerId, Authentication authentication) {
        if (isStaff(authentication)) return true;
        return payments.findById(paymentId).filter(payment -> payment.getCustomerId().equals(customerId))
            .map(payment -> canAccessCustomer(customerId, authentication)).orElse(false);
    }

    public boolean canAccessRefund(UUID refundId, Authentication authentication) {
        if (isStaff(authentication)) return true;
        return refunds.findById(refundId).flatMap(refund -> customers.findByPhone(authentication.getName())
            .map(customer -> customer.getId().equals(refund.getCustomerId()))).orElse(false);
    }

    public boolean canCreatePayment(UUID customerId, String terminalId, Authentication authentication) {
        if (isAdmin(authentication)) return true;
        if (hasRole(authentication, "AGENT")) {
            return customers.findByPhone(authentication.getName())
                .flatMap(customer -> agents.findById(customer.getId()))
                .filter(agent -> agent.isActive() && agent.getTerminalId().equals(terminalId)).isPresent();
        }
        if (hasRole(authentication, "CUSTOMER") && terminalId != null && !terminalId.isBlank()) return false;
        return canAccessCustomer(customerId, authentication);
    }

    public boolean canAccessAgentTerminal(String terminalId, Authentication authentication) {
        if (isStaff(authentication)) return true;
        if (!hasRole(authentication, "AGENT")) return false;
        return customers.findByPhone(authentication.getName())
            .flatMap(customer -> agents.findById(customer.getId()))
            .filter(agent -> agent.isActive() && agent.getTerminalId().equals(terminalId)).isPresent();
    }

    public boolean isAdmin(Authentication authentication) { return hasRole(authentication, "ADMIN"); }
    public boolean isStaff(Authentication authentication) {
        return hasRole(authentication, "ADMIN") || hasRole(authentication, "SUPPORT");
    }

    private boolean hasRole(Authentication authentication, String role) {
        return authentication != null && authentication.getAuthorities().stream()
            .anyMatch(authority -> authority.getAuthority().equals("ROLE_" + role));
    }
}
