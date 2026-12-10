package com.bancosabana.withdrawals.domain;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

public final class InstantFormat {

    private InstantFormat() {
    }

    public static String utc(Instant instant) {
        return instant.truncatedTo(ChronoUnit.SECONDS).toString();
    }
}
