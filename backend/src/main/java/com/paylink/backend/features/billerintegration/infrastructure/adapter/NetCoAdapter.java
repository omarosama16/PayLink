package com.paylink.backend.features.billerintegration.infrastructure.adapter;
import com.paylink.backend.features.billinquiry.domain.BillInquiryResult; import com.paylink.backend.features.billerintegration.domain.*; import com.paylink.backend.features.billercatalog.domain.BillerService; import com.paylink.backend.features.paymentprocessing.domain.*; import java.util.Map;
/** Reserved for Phase 2 batch-CSV integration; not selectable in the current phase. */
public class NetCoAdapter implements BillerAdapter {
 public BillInquiryResult inquireBill(BillerService s,String r,Map<String,String> f){throw new UnsupportedOperationException("NetCo batch CSV integration is deferred to Phase 2");}
 public BillerPaymentResult payBill(Payment p){throw new UnsupportedOperationException("NetCo batch CSV integration is deferred to Phase 2");}
 public PaymentState queryStatus(String r){return PaymentState.Unknown;}
}
