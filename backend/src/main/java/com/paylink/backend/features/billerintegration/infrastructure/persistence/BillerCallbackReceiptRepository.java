package com.paylink.backend.features.billerintegration.infrastructure.persistence;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.UUID;
public interface BillerCallbackReceiptRepository extends JpaRepository<BillerCallbackReceiptEntity,UUID>{boolean existsByBillerCodeAndPaymentReferenceAndState(String billerCode,String paymentReference,String state);}
