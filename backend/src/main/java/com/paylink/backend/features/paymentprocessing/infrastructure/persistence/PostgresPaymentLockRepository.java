package com.paylink.backend.features.paymentprocessing.infrastructure.persistence;

import com.paylink.backend.features.paymentprocessing.application.port.PaymentLockRepository;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PostgresPaymentLockRepository implements PaymentLockRepository {
    private final JdbcTemplate jdbc;

    public PostgresPaymentLockRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void acquireIdempotencyLock(String key) {
        jdbc.execute((ConnectionCallback<Void>) connection -> {
            try (var statement = connection.prepareStatement(
                "select pg_advisory_xact_lock(hashtextextended(?, 0))")) {
                statement.setString(1, key);
                statement.execute();
            }
            return null;
        });
    }
}
