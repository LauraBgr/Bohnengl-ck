package de.bohnenglueck.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests für Öffnungszeiten, Zeitfenster und die Tischvergabe der Reservierung. */
class ReservierungTest {

    private static final LocalDate DIENSTAG = LocalDate.of(2026, 11, 10);
    private static final LocalDate SAMSTAG = LocalDate.of(2026, 11, 14);
    private static final LocalDateTime VORHER = LocalDateTime.of(2026, 11, 1, 12, 0);

    private static final List<Tisch> TISCHE = List.of(
            new Tisch(1, "Fenster", 2, "Fenster"),
            new Tisch(2, "Mitte", 4, "Mitte"),
            new Tisch(3, "Tafel", 8, "Hinten"));

    private static Reservierung belegt(int tischId, String uhrzeit) {
        Reservierung r = new Reservierung();
        r.setTischId(tischId);
        r.setUhrzeit(LocalTime.parse(uhrzeit));
        return r;
    }

    @Test
    void werktagsVon7Bis17UhrHalbstuendlich() {
        List<LocalTime> zeiten = Reservierung.zeitfenster(DIENSTAG, VORHER);
        assertEquals(LocalTime.of(7, 0), zeiten.get(0));
        assertEquals(LocalTime.of(17, 0), zeiten.get(zeiten.size() - 1));   // 19 Uhr Schluss − 2 Stunden
        assertEquals(21, zeiten.size());
    }

    @Test
    void amWochenendeVon9Bis16Uhr() {
        List<LocalTime> zeiten = Reservierung.zeitfenster(SAMSTAG, VORHER);
        assertEquals(LocalTime.of(9, 0), zeiten.get(0));
        assertEquals(LocalTime.of(16, 0), zeiten.get(zeiten.size() - 1));
    }

    @Test
    void heuteFallenVergangeneZeitenWeg() {
        List<LocalTime> zeiten = Reservierung.zeitfenster(DIENSTAG, DIENSTAG.atTime(12, 10));
        assertEquals(LocalTime.of(12, 30), zeiten.get(0));
    }

    @Test
    void nichtInDerVergangenheitUndHoechstens60TageVoraus() {
        assertFalse(Reservierung.erlaubt(LocalDate.of(2026, 10, 31), LocalTime.of(10, 0), VORHER));
        assertTrue(Reservierung.erlaubt(VORHER.toLocalDate().plusDays(60), LocalTime.of(10, 0), VORHER));
        assertFalse(Reservierung.erlaubt(VORHER.toLocalDate().plusDays(61), LocalTime.of(10, 0), VORHER));
        assertFalse(Reservierung.erlaubt(DIENSTAG, LocalTime.of(10, 15), VORHER));   // keine halbe Stunde
        assertFalse(Reservierung.erlaubt(DIENSTAG, LocalTime.of(18, 0), VORHER));    // zu spät
    }

    @Test
    void ueberschneidungUnterZweiStunden() {
        assertTrue(Reservierung.ueberschneiden(LocalTime.of(12, 0), LocalTime.of(13, 30)));
        assertFalse(Reservierung.ueberschneiden(LocalTime.of(12, 0), LocalTime.of(14, 0)));
    }

    @Test
    void kleinsterPassenderTischWirdGenommen() {
        assertEquals(1, Tisch.freierTisch(TISCHE, List.of(), LocalTime.of(12, 0), 2).getId());
        assertEquals(2, Tisch.freierTisch(TISCHE, List.of(), LocalTime.of(12, 0), 3).getId());
        assertEquals(3, Tisch.freierTisch(TISCHE, List.of(), LocalTime.of(12, 0), 5).getId());
    }

    @Test
    void belegterTischWirdUebersprungen() {
        List<Reservierung> belegt = List.of(belegt(1, "11:00"));
        assertEquals(2, Tisch.freierTisch(TISCHE, belegt, LocalTime.of(12, 0), 2).getId());
        // zwei Stunden später ist der Fenstertisch wieder frei
        assertEquals(1, Tisch.freierTisch(TISCHE, belegt, LocalTime.of(13, 0), 2).getId());
    }

    @Test
    void stornierteReservierungBlockiertNicht() {
        Reservierung r = belegt(1, "12:00");
        r.setStorniertAm(VORHER);
        assertEquals(1, Tisch.freierTisch(TISCHE, List.of(r), LocalTime.of(12, 0), 2).getId());
    }

    @Test
    void alleBelegtOderZuGross() {
        List<Reservierung> belegt = List.of(belegt(1, "12:00"), belegt(2, "12:00"), belegt(3, "12:30"));
        assertNull(Tisch.freierTisch(TISCHE, belegt, LocalTime.of(12, 0), 2));
        assertNull(Tisch.freierTisch(TISCHE, List.of(), LocalTime.of(12, 0), 9));
    }
}
