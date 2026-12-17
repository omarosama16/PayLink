package com.paylink.backend.features.feeconfig.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "fee_and_limit_config")
public class FeeConfigEntity {
    @Id private UUID id;
    @Column(name = "basic_daily_limit", nullable = false, precision = 19, scale = 2) private BigDecimal basicDailyLimit;
    @Column(name = "verified_daily_limit", nullable = false, precision = 19, scale = 2) private BigDecimal verifiedDailyLimit;
    @Column(name = "min_single_payment_amount", nullable = false, precision = 19, scale = 2) private BigDecimal minSinglePaymentAmount;
    @Column(name = "max_single_payment_amount", nullable = false, precision = 19, scale = 2) private BigDecimal maxSinglePaymentAmount;
    @Column(name = "commission_rate", nullable = false, precision = 5, scale = 4) private BigDecimal commissionRate;
    @Column(name = "velocity_payment_threshold", nullable = false) private int velocityPaymentThreshold;
    @Column(name = "velocity_window_seconds", nullable = false) private int velocityWindowSeconds;
    @Column(name = "velocity_block_minutes", nullable = false) private int velocityBlockMinutes;
    @Column(name = "promotion_biller_code", length = 50) private String promotionBillerCode;
    @Column(name = "active_promotion_start") private Instant activePromotionStart;
    @Column(name = "active_promotion_end") private Instant activePromotionEnd;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected FeeConfigEntity() {}
    public FeeConfigEntity(UUID id) { this.id = id; }
    public UUID getId() { return id; }
    public BigDecimal getBasicDailyLimit() { return basicDailyLimit; }
    public BigDecimal getVerifiedDailyLimit() { return verifiedDailyLimit; }
    public BigDecimal getMinSinglePaymentAmount() { return minSinglePaymentAmount; }
    public BigDecimal getMaxSinglePaymentAmount() { return maxSinglePaymentAmount; }
    public BigDecimal getCommissionRate() { return commissionRate; }
    public int getVelocityPaymentThreshold() { return velocityPaymentThreshold; }
    public int getVelocityWindowSeconds() { return velocityWindowSeconds; }
    public int getVelocityBlockMinutes() { return velocityBlockMinutes; }
    public String getPromotionBillerCode() { return promotionBillerCode; }
    public Instant getActivePromotionStart() { return activePromotionStart; }
    public Instant getActivePromotionEnd() { return activePromotionEnd; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void update(BigDecimal basic, BigDecimal verified, BigDecimal minimum, BigDecimal maximum,
                       BigDecimal commission, int threshold, int windowSeconds, int blockMinutes,
                       String promotionCode, Instant promotionStart, Instant promotionEnd) {
        basicDailyLimit = basic; verifiedDailyLimit = verified; minSinglePaymentAmount = minimum;
        maxSinglePaymentAmount = maximum; commissionRate = commission; velocityPaymentThreshold = threshold;
        velocityWindowSeconds = windowSeconds; velocityBlockMinutes = blockMinutes;
        promotionBillerCode = promotionCode; activePromotionStart = promotionStart; activePromotionEnd = promotionEnd;
        updatedAt = Instant.now();
    }
}
