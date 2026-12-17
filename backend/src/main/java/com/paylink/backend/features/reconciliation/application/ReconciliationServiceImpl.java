package com.paylink.backend.features.reconciliation.application;

import com.paylink.backend.features.paymentprocessing.domain.*; import com.paylink.backend.features.reconciliation.domain.*;
import org.springframework.stereotype.Service; import java.time.Instant; import java.util.*;

@Service
public class ReconciliationServiceImpl implements ReconciliationService {
 @Override public ReconciliationReport reconcile(List<Payment> payments,SettlementFile file){if(file==null||file.records()==null)throw new IllegalArgumentException("Settlement file and records are required");Map<String,Payment> byReference=new HashMap<>();if(payments!=null)for(Payment p:payments)byReference.put(p.getReference(),p);Set<String> seen=new HashSet<>();int matched=0,unmatched=0;List<ReconciliationDiscrepancy> discrepancies=new ArrayList<>();
  for(SettlementRecord row:file.records()){if(row.paymentReference()==null||!seen.add(row.paymentReference())){unmatched++;continue;}Payment p=byReference.get(row.paymentReference());if(p==null){unmatched++;continue;}boolean stateMatch=(row.settlementStatus()==SettlementStatus.PAID&&p.getCurrentState()==PaymentState.Completed)||(row.settlementStatus()==SettlementStatus.FAILED&&(p.getCurrentState()==PaymentState.Failed||p.getCurrentState()==PaymentState.Refunded))||(row.settlementStatus()==SettlementStatus.PENDING&&p.getCurrentState()==PaymentState.Unknown);boolean amountMatch=row.amount()!=null&&row.amount().compareTo(p.getAmount())==0;if(stateMatch&&amountMatch)matched++;else discrepancies.add(new ReconciliationDiscrepancy(UUID.randomUUID(),p.getReference(),row.billerReference(),p.getCurrentState(),row.settlementStatus(),!stateMatch?"Settlement state differs from PayLink state":"Settlement amount differs from payment amount"));
  }
  return new ReconciliationReport(UUID.randomUUID(),Instant.now(),matched,unmatched,discrepancies.size(),List.copyOf(discrepancies));
 }
}
