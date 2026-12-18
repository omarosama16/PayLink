package com.paylink.backend.features.billerintegration.application;

import com.paylink.backend.features.billercatalog.domain.Biller;
import com.paylink.backend.features.billerintegration.domain.BillerAdapter;

public interface BillerAdapterFactory {
    BillerAdapter getAdapter(Biller biller);
}
