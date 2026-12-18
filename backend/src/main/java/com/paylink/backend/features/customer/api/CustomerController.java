package com.paylink.backend.features.customer.api;

import com.paylink.backend.features.customer.api.dto.CustomerActionRequest;
import com.paylink.backend.features.customer.api.dto.CustomerResponse;
import com.paylink.backend.features.customer.api.dto.RegisterCustomerRequest;
import com.paylink.backend.features.customer.application.CustomerService;
import com.paylink.backend.features.customer.domain.Customer;
import jakarta.validation.Valid;
import java.util.UUID;
import java.util.Map;
import java.util.HashMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import com.paylink.backend.shared.security.ActorIdentity;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {
    private final CustomerService customers;

    public CustomerController(CustomerService customers) { this.customers = customers; }

    @PostMapping
    public CustomerResponse register(@Valid @RequestBody RegisterCustomerRequest request) {
        return toResponse(customers.register(request.name(), request.phone(), request.password()));
    }

    @GetMapping("/me")
    public Map<String, Object> me(Authentication authentication) {
        var roles = authentication.getAuthorities().stream().map(authority -> authority.getAuthority()).toList();
        String role = roles.stream().filter(value -> value.startsWith("ROLE_")).findFirst()
            .map(value -> value.substring("ROLE_".length())).orElse("UNKNOWN");
        Map<String, Object> profile = new HashMap<>();
        profile.put("username", authentication.getName());
        profile.put("name", authentication.getName());
        profile.put("roles", roles);
        profile.put("role", role);
        if ("CUSTOMER".equals(role) || "AGENT".equals(role)) {
            var customer = customers.getCustomerByPhone(authentication.getName());
            profile.put("customerId", customer.getId());
            profile.put("name", customer.getName());
            profile.put("phone", customer.getPhone());
            profile.put("verificationLevel", customer.getVerificationLevel());
            profile.put("blocked", customer.isBlocked());
            if ("AGENT".equals(role)) {
                var agent = customers.getAgentByCustomerId(customer.getId());
                profile.put("terminalId", agent.getTerminalId());
                profile.put("active", agent.isActive());
            }
        }
        return profile;
    }

    @GetMapping("/by-phone")
    @PreAuthorize("@ownership.canLookupCustomer(authentication)")
    public CustomerResponse getByPhone(@RequestParam String phone) {
        return toResponse(customers.getCustomerByPhone(phone));
    }

    @GetMapping("/{customerId}")
    @PreAuthorize("@ownership.canAccessCustomer(#customerId, authentication)")
    public CustomerResponse get(@PathVariable UUID customerId) { return toResponse(customers.getCustomer(customerId)); }

    @PatchMapping("/{customerId}/verification")
    @PreAuthorize("hasRole('ADMIN')")
    public CustomerResponse verify(@PathVariable UUID customerId, @Valid @RequestBody CustomerActionRequest request,
                                   Authentication authentication) {
        return toResponse(customers.upgradeToVerified(customerId, ActorIdentity.id(authentication), request.reason()));
    }

    @PatchMapping("/{customerId}/block")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT')")
    public CustomerResponse block(@PathVariable UUID customerId, @Valid @RequestBody CustomerActionRequest request,
                                  Authentication authentication) {
        return toResponse(customers.block(customerId, ActorIdentity.id(authentication), ActorIdentity.role(authentication),
            request.reason(), request.blockedUntil()));
    }

    @PatchMapping("/{customerId}/unblock")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT')")
    public CustomerResponse unblock(@PathVariable UUID customerId, @Valid @RequestBody CustomerActionRequest request,
                                    Authentication authentication) {
        return toResponse(customers.unblock(customerId, ActorIdentity.id(authentication), ActorIdentity.role(authentication), request.reason()));
    }

    private CustomerResponse toResponse(Customer customer) {
        return new CustomerResponse(customer.getId(), customer.getName(), customer.getPhone(),
            customer.getVerificationLevel(), customer.isBlocked(), customer.getBlockedUntil());
    }
}
