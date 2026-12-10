package com.bancosabana.withdrawals.api;

import java.util.List;

public record WithdrawalListResponse(
        WithdrawalSummaryResponse resumen,
        List<WithdrawalItemResponse> ordenes,
        String siguiente
) {
}
