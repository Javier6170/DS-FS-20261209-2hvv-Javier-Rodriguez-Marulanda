package com.bancosabana.withdrawals.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class WithdrawalDomainTest {

    @Test
    void dispensableAmountsFollowBillRules() {
        assertTrue(MoneyRules.dispensable(20_000L));
        assertTrue(MoneyRules.dispensable(40_000L));
        assertTrue(MoneyRules.dispensable(50_000L));
        assertFalse(MoneyRules.dispensable(30_000L));
        assertFalse(MoneyRules.dispensable(25_000L));
    }

    @Test
    void documentsFollowTypeLength() {
        assertTrue(DocumentRules.validNumber("CC", "79845120"));
        assertFalse(DocumentRules.validNumber("CC", "12345"));
        assertTrue(DocumentRules.validNumber("CE", "4471203"));
        assertFalse(DocumentRules.validNumber("CE", "44712034"));
    }

    @Test
    void expiredActiveOrderBecomesExpiredAtQueryTime() {
        Instant expiresAt = Instant.parse("2026-12-15T14:40:00Z");
        Instant now = Instant.parse("2026-12-15T15:00:00Z");
        assertEquals("VENCIDA", EffectiveStatus.of("VIGENTE", expiresAt, now));
        assertEquals("VIGENTE", EffectiveStatus.of("VIGENTE", Instant.parse("2026-12-15T15:18:30Z"), now));
        assertEquals("COBRADA", EffectiveStatus.of("COBRADA", expiresAt, now));
    }

    @Test
    void colombiaDayStartsAtFiveUtc() {
        ColombiaDay day = ColombiaDay.containing(Instant.parse("2026-12-15T15:00:00Z"));
        assertEquals(Instant.parse("2026-12-15T05:00:00Z"), day.startInclusive());
        assertEquals(Instant.parse("2026-12-16T05:00:00Z"), day.endExclusive());
        ColombiaDay previous = ColombiaDay.containing(Instant.parse("2026-12-15T03:40:05Z"));
        assertEquals(Instant.parse("2026-12-14T05:00:00Z"), previous.startInclusive());
    }

    @Test
    void maskingKeepsLastFourCharacters() {
        assertEquals("XXXXXX5581", Masking.mask("2310045581"));
        assertEquals("XXXXXX8877", Masking.mask("1015998877"));
        assertEquals("XXXX5120", Masking.mask("79845120"));
    }

    @Test
    void utcInstantsStayAtSecondPrecision() {
        assertEquals("2026-12-15T15:00:00Z", InstantFormat.utc(Instant.parse("2026-12-15T15:00:00.294259700Z")));
    }
}
