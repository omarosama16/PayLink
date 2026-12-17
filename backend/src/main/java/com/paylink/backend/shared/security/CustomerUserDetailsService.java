package com.paylink.backend.shared.security;

import com.paylink.backend.features.customer.infrastructure.persistence.AgentJpaRepository;
import com.paylink.backend.features.customer.infrastructure.persistence.CustomerJpaRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class CustomerUserDetailsService implements UserDetailsService {
    private final CustomerJpaRepository customers;
    private final AgentJpaRepository agents;
    private final PasswordEncoder passwords;
    private final String adminUsername;
    private final String adminPassword;
    private final String supportUsername;
    private final String supportPassword;
    private final UserDetails adminUser;
    private final UserDetails supportUser;

    public CustomerUserDetailsService(CustomerJpaRepository customers, AgentJpaRepository agents,
        PasswordEncoder passwords, @Value("${paylink.security.admin-username:admin}") String adminUsername,
        @Value("${paylink.security.admin-password}") String adminPassword,
        @Value("${paylink.security.support-username:support}") String supportUsername,
        @Value("${paylink.security.support-password}") String supportPassword) {
        this.customers = customers;
        this.agents = agents;
        this.passwords = passwords;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
        this.supportUsername = supportUsername;
        this.supportPassword = supportPassword;
        this.adminUser = employee(adminUsername, adminPassword, "ADMIN");
        this.supportUser = employee(supportUsername, supportPassword, "SUPPORT");
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        if (adminUsername.equals(username)) return adminUser;
        if (supportUsername.equals(username)) return supportUser;

        String phone = username.replaceAll("[\\s()-]", "");
        var customer = customers.findByPhone(phone)
            .orElseThrow(() -> new UsernameNotFoundException("Account not found"));
        if (customer.getPasswordHash() == null) throw new UsernameNotFoundException("Account has no login password");
        String role = agents.findById(customer.getId()).filter(agent -> agent.isActive()).isPresent() ? "AGENT" : "CUSTOMER";
        return User.withUsername(customer.getPhone()).password(customer.getPasswordHash()).roles(role).build();
    }

    private UserDetails employee(String username, String password, String role) {
        return User.withUsername(username).password(passwords.encode(password)).roles(role).build();
    }
}
