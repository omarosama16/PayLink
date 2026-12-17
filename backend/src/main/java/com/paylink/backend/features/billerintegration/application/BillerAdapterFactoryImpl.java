package com.paylink.backend.features.billerintegration.application;
import com.paylink.backend.features.billercatalog.domain.Biller; import com.paylink.backend.features.billerintegration.domain.BillerAdapter; import org.springframework.stereotype.Component; import java.util.*;
@Component
public class BillerAdapterFactoryImpl implements BillerAdapterFactory {
 private final Map<String,BillerAdapter> adapters;
 public BillerAdapterFactoryImpl(List<BillerAdapter> adapters){Map<String,BillerAdapter> m=new HashMap<>();for(BillerAdapter a:adapters){String key=a.getClass().getSimpleName().replace("Adapter","").toUpperCase(Locale.ROOT);m.put(key,a);}this.adapters=Map.copyOf(m);}
 @Override public BillerAdapter getAdapter(Biller biller){if(biller==null||!biller.active())throw new IllegalArgumentException("Biller is inactive or missing");String code=biller.code().replaceAll("[^A-Za-z0-9]","").toUpperCase(Locale.ROOT);BillerAdapter a=adapters.get(code);if(a==null)a=adapters.get(biller.protocol().toUpperCase(Locale.ROOT));if(a==null)throw new IllegalArgumentException("Unsupported biller protocol: "+biller.protocol());return a;}
}
