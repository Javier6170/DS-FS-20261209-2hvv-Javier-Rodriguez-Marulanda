package com.bancosabana.withdrawals.api;

import java.util.List;

public record ApiError(String codigo, String mensaje, List<FieldIssue> campos) {
}
