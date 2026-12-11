package de.bohnenglueck.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests für das Blättern: Seitennummer aus der Adresse, OFFSET und Anzahl der Seiten. */
class SeiteTest {

    @Test
    void seitennummerAusDerAdresse() {
        assertEquals(1, Seite.nummerAus(null));
        assertEquals(1, Seite.nummerAus("abc"));
        assertEquals(1, Seite.nummerAus("-3"));
        assertEquals(4, Seite.nummerAus("4"));
    }

    @Test
    void versatzUndAnzahlSeiten() {
        assertEquals(40, Seite.versatz(3, 20));
        Seite<String> s = new Seite<>(List.of(), 3, 20, 41);
        assertEquals(3, s.getAnzahlSeiten());
        assertTrue(s.isHatVorherige());
        assertFalse(s.isHatNaechste());
    }

    @Test
    void leereListeHatEineSeite() {
        assertEquals(1, new Seite<>(List.of(), 1, 20, 0).getAnzahlSeiten());
    }
}
