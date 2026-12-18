package com.paylink.backend.shared.security;

import com.paylink.backend.features.customer.infrastructure.persistence.AgentJpaRepository;
import com.paylink.backend.features.customer.infrastructure.persistence.CustomerJpaRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomerUserDetailsService implements UserDetailsService {
    private final CustomerJpaRepository customers;
    private final AgentJpaRepository agents;
    private final StaffAccountJpaRepository staffAccounts;

    public CustomerUserDetailsService(CustomerJpaRepository customers, AgentJpaRepository agents,
        StaffAccountJpaRepository staffAccounts) {
        this.customers = customers;
        this.agents = agents;
        this.staffAccounts = staffAccounts;
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        var staff = staffAccounts.findByUsernameIgnoreCaseAndActiveTrue(username);
        if (staff.isPresent()) {
            var account = staff.get();
            return User.withUsername(account.getUsername())
                .password(account.getPasswordHash())
                .roles(account.getRole())
                .build();
        }

        String phone = username.replaceAll("[\\s()-]", "");
        var customer = customers.findByPhone(phone)
            .orElseThrow(() -> new UsernameNotFoundException("Account not found"));
        if (customer.getPasswordHash() == null) throw new UsernameNotFoundException("Account has no login password");
        String role = agents.findById(customer.getId()).filter(agent -> agent.isActive()).isPresent() ? "AGENT" : "CUSTOMER";
        return User.withUsername(customer.getPhone()).password(customer.getPasswordHash()).roles(role).build();
    }
}
