package com.paylink.backend.features.billercatalog.application;

import com.paylink.backend.features.billercatalog.domain.Biller;
import com.paylink.backend.features.billercatalog.domain.BillerService;

public record BillerServiceContext(Biller biller, BillerService service) {}
