package com.paylink.backend.features.feeconfig.application;

import com.paylink.backend.features.feeconfig.domain.FeeAndLimitConfig;
import java.util.UUID;

public interface FeeConfigurationService {
    /** Return the latest active fee and limit configuration. */
    FeeAndLimitConfig getActiveConfiguration();

    /** Validate and persist an admin change, audit who/when/why, and activate it immediately. */
    FeeAndLimitConfig updateConfiguration(FeeAndLimitConfig configuration, UUID adminId, String reason);
}
