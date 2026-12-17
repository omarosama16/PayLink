package com.paylink.backend.shared.security;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.security.core.Authentication;

public final class ActorIdentity {
    private ActorIdentity() {}

    public static UUID id(Authentication authentication) {
        return UUID.nameUUIDFromBytes(authentication.getName().getBytes(StandardCharsets.UTF_8));
    }

    public static String role(Authentication authentication) {
        return authentication.getAuthorities().stream().map(authority -> authority.getAuthority())
            .filter(authority -> authority.startsWith("ROLE_")).findFirst()
            .map(authority -> authority.substring("ROLE_".length())).orElse("UNKNOWN");
    }
}
