package com.bancosabana.withdrawals.repository;

import java.time.Instant;

public record StoredOrder(
        String id,
        String accountNumber,
        long amount,
        String documentType,
        String documentNumber,
        String status,
        Instant createdAt,
        Instant expiresAt,
        Instant collectedAt
) {
}
