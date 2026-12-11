package de.bohnenglueck.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

/** Tests für Preise, Gruppenrabatt und Stornofrist einer Workshop-Buchung. */
class BuchungTest {

    private static Buchung buchung(int personen, LocalDate datum, String uhrzeit) {
        Workshop w = new Workshop(1, "Latte Art", "Muster", "2 Stunden", "Alle", 10, 45.0);
        Buchung b = new Buchung();
        b.setTermin(new Termin(1, datum, w, uhrzeit, 0));
        b.setPersonen(personen);
        return b;
    }

    @Test
    void ohneRabattBisDreiPersonen() {
        Buchung b = buchung(3, LocalDate.of(2026, 12, 5), "14:00 – 16:00");
        assertEquals(0, b.getRabattProzent());
        assertEquals(135.0, b.getGesamtpreis());
    }

    @Test
    void zehnProzentAbVierPersonen() {
        Buchung b = buchung(4, LocalDate.of(2026, 12, 5), "14:00 – 16:00");
        assertEquals(10, b.getRabattProzent());
        assertEquals(18.0, b.getRabatt());
        assertEquals(162.0, b.getGesamtpreis());
    }

    @Test
    void stornierenBisAchtundvierzigStundenVorher() {
        Buchung b = buchung(2, LocalDate.of(2026, 12, 5), "14:00 – 16:00");
        assertTrue(b.isStornierbar(LocalDateTime.of(2026, 12, 3, 13, 59)));    // 48 h + 1 min vorher
        assertFalse(b.isStornierbar(LocalDateTime.of(2026, 12, 3, 14, 0)));    // genau 48 h vorher: zu spät
        assertFalse(b.isStornierbar(LocalDateTime.of(2026, 12, 5, 9, 0)));     // am selben Tag
    }

    @Test
    void stornierteBuchungIstNichtNochmalStornierbar() {
        Buchung b = buchung(2, LocalDate.of(2026, 12, 5), "14:00 – 16:00");
        b.setStorniertAm(LocalDateTime.of(2026, 11, 1, 10, 0));
        assertTrue(b.isStorniert());
        assertFalse(b.isStornierbar(LocalDateTime.of(2026, 11, 2, 10, 0)));
    }
}
