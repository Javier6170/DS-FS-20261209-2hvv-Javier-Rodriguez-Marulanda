package com.bancosabana.withdrawals.config;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClockConfig {

    private static final Instant DEMO_ANCHOR = Instant.parse("2026-12-15T15:00:00Z");

    @Bean
    Clock clock(@Value("${app.clock.fixed:false}") boolean fixed) {
        if (fixed) {
            return Clock.fixed(DEMO_ANCHOR, ZoneOffset.UTC);
        }
        Instant startedAt = Instant.now();
        return new Clock() {
            @Override
            public ZoneId getZone() {
                return ZoneOffset.UTC;
            }

            @Override
            public Clock withZone(ZoneId zone) {
                return this;
            }

            @Override
            public Instant instant() {
                return DEMO_ANCHOR.plus(Duration.between(startedAt, Instant.now()));
            }
        };
    }
}
