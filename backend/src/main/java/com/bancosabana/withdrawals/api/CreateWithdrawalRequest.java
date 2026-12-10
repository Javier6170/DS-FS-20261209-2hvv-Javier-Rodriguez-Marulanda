package com.bancosabana.withdrawals.api;

import com.fasterxml.jackson.databind.JsonNode;

public record CreateWithdrawalRequest(String cuenta, JsonNode monto, BeneficiaryRequest beneficiario) {
}
