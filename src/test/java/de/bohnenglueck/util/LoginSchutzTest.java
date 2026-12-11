package de.bohnenglueck.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests für den Brute-Force-Schutz. Statt 15 Minuten zu warten, bekommt der LoginSchutz eine
 * Test-Uhr, die wir per vorspulen() verstellen.
 */
class LoginSchutzTest {

    /** Eine Uhr, die nur weitergeht, wenn wir es sagen. */
    static class TestUhr extends Clock {
        Instant jetzt = Instant.parse("2026-11-06T12:00:00Z");
        void vorspulen(Duration d) { jetzt = jetzt.plus(d); }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return jetzt; }
    }

    private TestUhr uhr;
    private LoginSchutz schutz;

    @BeforeEach   // läuft vor jedem einzelnen Test: frischer Zustand
    void vorbereiten() {
        uhr = new TestUhr();
        schutz = new LoginSchutz(uhr);
    }

    @Test
    void vierFehlversucheSperrenNoch() {
        for (int i = 0; i < 4; i++) schutz.fehlversuch("kunde:a@b.de");
        assertEquals(0, schutz.gesperrtMinuten("kunde:a@b.de"));
    }

    @Test
    void fuenfterFehlversuchSperrtFuenfzehnMinuten() {
        for (int i = 0; i < 5; i++) schutz.fehlversuch("kunde:a@b.de");
        assertEquals(15, schutz.gesperrtMinuten("kunde:a@b.de"));
        uhr.vorspulen(Duration.ofMinutes(10));
        assertEquals(5, schutz.gesperrtMinuten("kunde:a@b.de"));
        uhr.vorspulen(Duration.ofMinutes(5));
        assertEquals(0, schutz.gesperrtMinuten("kunde:a@b.de"));
    }

    @Test
    void erfolgSetztZurueck() {
        for (int i = 0; i < 4; i++) schutz.fehlversuch("kunde:a@b.de");
        schutz.erfolg("kunde:a@b.de");
        schutz.fehlversuch("kunde:a@b.de");
        assertEquals(0, schutz.gesperrtMinuten("kunde:a@b.de"));
    }

    @Test
    void grossKleinschreibungEgalUndKontenGetrennt() {
        for (int i = 0; i < 5; i++) schutz.fehlversuch("kunde:A@B.de");
        assertTrue(schutz.gesperrtMinuten("kunde:a@b.de") > 0);
        assertEquals(0, schutz.gesperrtMinuten("kunde:andere@b.de"));
    }
}
