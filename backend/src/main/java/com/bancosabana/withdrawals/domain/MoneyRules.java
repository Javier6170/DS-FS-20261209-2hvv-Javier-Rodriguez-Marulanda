package com.bancosabana.withdrawals.domain;

public final class MoneyRules {

    public static final long MIN_AMOUNT = 20_000L;
    public static final long MAX_AMOUNT = 2_000_000L;

    private MoneyRules() {
    }

    public static boolean withinRange(long amount) {
        return amount >= MIN_AMOUNT && amount <= MAX_AMOUNT;
    }

    public static boolean dispensable(long amount) {
        return amount % 10_000L == 0 && amount != 30_000L;
    }
}
