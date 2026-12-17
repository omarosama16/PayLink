package com.paylink.backend.features.customer.api;

import com.paylink.backend.features.customer.api.dto.CustomerResponse;
import com.paylink.backend.features.customer.api.dto.RegisterAgentRequest;
import com.paylink.backend.features.customer.application.CustomerService;
import com.paylink.backend.features.customer.domain.Agent;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/agents")
public class AgentController {
    private final CustomerService customers;

    public AgentController(CustomerService customers) { this.customers = customers; }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public CustomerResponse register(@Valid @RequestBody RegisterAgentRequest request) {
        return toResponse(customers.registerAgent(request.name(), request.phone(), request.terminalId(), request.password()));
    }

    @GetMapping("/terminals/{terminalId}")
    @PreAuthorize("@ownership.canAccessAgentTerminal(#terminalId, authentication)")
    public CustomerResponse getByTerminal(@PathVariable String terminalId) {
        return toResponse(customers.getAgentByTerminalId(terminalId));
    }

    private CustomerResponse toResponse(Agent agent) {
        return new CustomerResponse(agent.getId(), agent.getName(), agent.getPhone(), agent.getVerificationLevel(),
            agent.isBlocked(), agent.getBlockedUntil());
    }
}
