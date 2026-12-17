package com.paylink.backend.features.agentcommission.application;

import com.paylink.backend.features.customer.domain.Agent;
import com.paylink.backend.features.wallet.domain.*;
import com.paylink.backend.features.feeconfig.domain.FeeAndLimitConfig;
import com.paylink.backend.features.paymentprocessing.domain.*;
import java.math.BigDecimal; import java.math.RoundingMode; import java.time.Instant; import java.util.UUID;

/** Pure commission policy. Persistence is performed by the wallet/ledger application boundary. */
public class CommissionCalculator {
 private final FeeAndLimitConfig config;
 public CommissionCalculator(FeeAndLimitConfig config){this.config=config;}
 public BigDecimal calculateCommission(BigDecimal serviceFee){if(serviceFee==null||serviceFee.signum()<=0)return new BigDecimal("0.00");BigDecimal rate=config==null||config.commissionRate()==null?new BigDecimal("0.4000"):config.commissionRate();if(rate.signum()<0||rate.compareTo(BigDecimal.ONE)>0)throw new IllegalStateException("Commission rate must be between 0 and 1");return serviceFee.multiply(rate).setScale(2,RoundingMode.HALF_UP);}
 public LedgerEntry creditOnCompletion(Payment payment,Agent agent,Wallet wallet){if(payment==null||agent==null||wallet==null)throw new IllegalArgumentException("Payment, agent and wallet are required");if(!agent.isActive())throw new IllegalStateException("Inactive agent cannot earn commission");if(payment.getCurrentState()!=PaymentState.Completed)throw new IllegalStateException("Commission is credited only for completed payments");BigDecimal commission=calculateCommission(payment.getFee());if(commission.signum()==0)return null;return new LedgerEntry(UUID.randomUUID(),LedgerEntryType.COMMISSION,commission,"COMMISSION:"+payment.getReference(),Instant.now());}
}
