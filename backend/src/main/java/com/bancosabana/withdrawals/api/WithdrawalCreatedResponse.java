package com.bancosabana.withdrawals.api;

public record WithdrawalCreatedResponse(
        String id,
        String estado,
        String codigo,
        String cuenta,
        long monto,
        BeneficiaryResponse beneficiario,
        String creadaEn,
        String expiraEn,
        long saldoDisponible,
        long cupoDisponibleHoy
) {
}
