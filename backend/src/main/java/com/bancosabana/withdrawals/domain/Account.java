package com.bancosabana.withdrawals.domain;

public record Account(
        String accountNumber,
        String customerId,
        String accountType,
        String status,
        long balance
) {
    public boolean active() {
        return "ACTIVA".equals(status);
    }
}
