package com.paylink.backend.features.billerintegration.infrastructure.adapter;

import com.paylink.backend.features.billercatalog.domain.Biller;
import com.paylink.backend.features.billerintegration.application.BillerAdapterFactory;
import com.paylink.backend.features.billerintegration.domain.BillerAdapter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class DefaultBillerAdapterFactory implements BillerAdapterFactory {
    private final Map<String, BillerAdapter> adapters;

    public DefaultBillerAdapterFactory(List<BillerAdapter> adapters) {
        this.adapters = adapters.stream().collect(Collectors.toUnmodifiableMap(
            adapter -> adapter.getClass().getSimpleName().replace("Adapter", "").toUpperCase(Locale.ROOT),
            Function.identity()));
    }

    @Override
    public BillerAdapter getAdapter(Biller biller) {
        if (biller == null || !biller.active()) throw new IllegalArgumentException("An active biller is required");
        BillerAdapter adapter = adapters.get(biller.code().toUpperCase(Locale.ROOT));
        if (adapter == null) throw new IllegalArgumentException("No adapter is configured for biller " + biller.code());
        return adapter;
    }
}
