package com.bancosabana.withdrawals.domain;

public final class Masking {

    private Masking() {
    }

    public static String mask(String value) {
        if (value == null) {
            return null;
        }
        if (value.length() <= 4) {
            return value;
        }
        return "X".repeat(value.length() - 4) + value.substring(value.length() - 4);
    }
}
