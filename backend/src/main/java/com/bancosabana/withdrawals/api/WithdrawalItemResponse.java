package com.bancosabana.withdrawals.api;

public record WithdrawalItemResponse(
        String id,
        String estado,
        long monto,
        BeneficiaryResponse beneficiario,
        String creadaEn,
        String expiraEn,
        String cobradaEn
) {
}
