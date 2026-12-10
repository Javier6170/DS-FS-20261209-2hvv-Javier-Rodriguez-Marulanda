package com.bancosabana.withdrawals.domain;

public record CustomerLimits(long dailyCap, int maxActiveOrders) {

    public static CustomerLimits forCustomer(String customerId) {
        if (customerId != null && customerId.startsWith("E-")) {
            return new CustomerLimits(400_000_000L, 5000);
        }
        return new CustomerLimits(2_000_000L, 3);
    }
}
