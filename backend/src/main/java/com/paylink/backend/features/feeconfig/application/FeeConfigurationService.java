package com.paylink.backend.features.feeconfig.application;

import com.paylink.backend.features.feeconfig.domain.FeeAndLimitConfig;
import java.util.UUID;

public interface FeeConfigurationService {
    /** TODO: Return the latest active fee and limit configuration without a process restart. */
    FeeAndLimitConfig getActiveConfiguration();

    /** TODO: Validate and persist an admin change, audit who/when/why, and make it active immediately. */
    FeeAndLimitConfig updateConfiguration(FeeAndLimitConfig configuration, UUID adminId, String reason);
}
