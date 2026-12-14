package com.paylink.backend.features.billercatalog.domain;

import java.util.UUID;

public record Biller(UUID id, String code, String name, String protocol, boolean active) {}
