package com.bancosabana.withdrawals.repository;

public record AccountSummary(long reservedAmount, long activeCount, long dailyUsage) {
}
