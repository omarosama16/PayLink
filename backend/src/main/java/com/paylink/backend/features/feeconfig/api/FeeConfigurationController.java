package com.paylink.backend.features.feeconfig.api;

import com.paylink.backend.features.customer.domain.VerificationLevel;
import com.paylink.backend.features.feeconfig.api.dto.FeeConfigurationRequest;
import com.paylink.backend.features.feeconfig.api.dto.FeeConfigurationResponse;
import com.paylink.backend.features.feeconfig.application.FeeConfigurationService;
import com.paylink.backend.features.feeconfig.domain.FeeAndLimitConfig;
import jakarta.validation.Valid;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import com.paylink.backend.shared.security.ActorIdentity;

@RestController
@RequestMapping("/api/admin/fee-configuration")
public class FeeConfigurationController {
    private final FeeConfigurationService configurations;
    public FeeConfigurationController(FeeConfigurationService configurations) { this.configurations = configurations; }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT')")
    public FeeConfigurationResponse get() { return FeeConfigurationResponse.from(configurations.getActiveConfiguration()); }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public FeeConfigurationResponse update(@Valid @RequestBody FeeConfigurationRequest request, Authentication authentication) {
        var limits = Map.of(VerificationLevel.BASIC, request.basicDailyLimit(),
            VerificationLevel.VERIFIED, request.verifiedDailyLimit());
        var rules = request.feeRules().stream().map(FeeConfigurationRequest.FeeRuleRequest::toDomain).toList();
        FeeAndLimitConfig config = new FeeAndLimitConfig(limits, request.minSinglePaymentAmount(),
            request.maxSinglePaymentAmount(), request.commissionRate(), request.velocityPaymentThreshold(),
            Duration.ofSeconds(request.velocityWindowSeconds()), Duration.ofMinutes(request.velocityBlockMinutes()),
            request.promotionBillerCode(), request.activePromotionStart(), request.activePromotionEnd(), Instant.now(), rules);
        return FeeConfigurationResponse.from(configurations.updateConfiguration(config, ActorIdentity.id(authentication), request.reason()));
    }
}
