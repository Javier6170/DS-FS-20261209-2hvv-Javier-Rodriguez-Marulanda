package com.bancosabana.withdrawals.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

public record ColombiaDay(Instant startInclusive, Instant endExclusive) {

    private static final ZoneOffset COLOMBIA = ZoneOffset.ofHours(-5);

    public static ColombiaDay containing(Instant instant) {
        LocalDate date = instant.atOffset(COLOMBIA).toLocalDate();
        Instant start = date.atStartOfDay().toInstant(COLOMBIA);
        Instant end = date.plusDays(1).atStartOfDay().toInstant(COLOMBIA);
        return new ColombiaDay(start, end);
    }
}
