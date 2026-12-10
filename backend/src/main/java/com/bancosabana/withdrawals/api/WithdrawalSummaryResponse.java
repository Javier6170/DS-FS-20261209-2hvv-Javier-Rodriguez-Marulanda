package com.bancosabana.withdrawals.api;

public record WithdrawalSummaryResponse(long saldoDisponible, long cupoDisponibleHoy, long ordenesVigentes) {
}
