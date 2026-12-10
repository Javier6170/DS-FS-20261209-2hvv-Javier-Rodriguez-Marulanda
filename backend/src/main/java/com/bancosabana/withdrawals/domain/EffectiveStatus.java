package com.bancosabana.withdrawals.domain;

import java.time.Instant;

public final class EffectiveStatus {

    private EffectiveStatus() {
    }

    public static String of(String storedStatus, Instant expiresAt, Instant now) {
        if ("VIGENTE".equals(storedStatus) && !now.isBefore(expiresAt)) {
            return "VENCIDA";
        }
        return storedStatus;
    }

    public static boolean active(String storedStatus, Instant expiresAt, Instant now) {
        return "VIGENTE".equals(of(storedStatus, expiresAt, now));
    }
}
