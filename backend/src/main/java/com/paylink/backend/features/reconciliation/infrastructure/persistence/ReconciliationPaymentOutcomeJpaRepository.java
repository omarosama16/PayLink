package com.paylink.backend.features.reconciliation.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ReconciliationPaymentOutcomeJpaRepository
    extends JpaRepository<ReconciliationPaymentOutcomeEntity, String> {}
