package com.paylink.backend.features.billerintegration.application;

import com.paylink.backend.features.billercatalog.domain.Biller;
import com.paylink.backend.features.billerintegration.domain.BillerAdapter;

public interface BillerAdapterFactory {
    /** TODO: Resolve the adapter for an active biller without coupling callers to concrete providers. */
    BillerAdapter getAdapter(Biller biller);
}
