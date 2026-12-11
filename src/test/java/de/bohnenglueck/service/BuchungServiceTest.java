package de.bohnenglueck.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.bohnenglueck.db.BuchungDao;
import de.bohnenglueck.db.WorkshopDao;
import de.bohnenglueck.model.Buchung;
import de.bohnenglueck.model.Termin;
import de.bohnenglueck.model.Workshop;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/**
 * Tests für den BuchungService OHNE Datenbank.
 * Statt der echten DAOs bekommt der Service „Attrappen“ (Unterklassen, die nur so tun),
 * über den zweiten Konstruktor. So prüfen wir nur die Geschäftsregeln.
 */
class BuchungServiceTest {

    private static final Workshop LATTE_ART = new Workshop(2, "Latte Art", "Muster", "2 Stunden", "Alle", 10, 45.0);

    /** Attrappe: hält genau eine Buchung im Speicher und merkt sich, ob storniert wurde. */
    static class FalscheBuchungen extends BuchungDao {
        Buchung buchung;
        boolean storniert;
        @Override public Buchung finde(int id) { return buchung != null && buchung.getId() == id ? buchung : null; }
        @Override public boolean stornieren(int id, Integer kundeId) { storniert = true; return true; }
    }

    private static Buchung buchungVonKunde(int kundeId, LocalDate datum) {
        Buchung b = new Buchung();
        b.setId(5);
        b.setBuchungsnummer("WS-2026-00005");
        b.setKundeId(kundeId);
        b.setPersonen(2);
        b.setTermin(new Termin(1, datum, LATTE_ART, "14:00 – 16:00", 2));
        return b;
    }

    @Test
    void kundeStorniertEigeneBuchungRechtzeitig() throws GeschaeftsFehler {
        FalscheBuchungen dao = new FalscheBuchungen();
        dao.buchung = buchungVonKunde(1, LocalDate.now().plusDays(10));
        new BuchungService(dao, new WorkshopDao()).stornierenDurchKunde(5, 1);
        assertTrue(dao.storniert);
    }

    @Test
    void fremdeBuchungDarfNichtStorniertWerden() {
        FalscheBuchungen dao = new FalscheBuchungen();
        dao.buchung = buchungVonKunde(1, LocalDate.now().plusDays(10));
        BuchungService service = new BuchungService(dao, new WorkshopDao());
        assertThrows(GeschaeftsFehler.class, () -> service.stornierenDurchKunde(5, 2));
    }

    @Test
    void zuKurzfristigFuerKundenAberNichtFuerAdmin() throws GeschaeftsFehler {
        FalscheBuchungen dao = new FalscheBuchungen();
        dao.buchung = buchungVonKunde(1, LocalDate.now().plusDays(1));   // weniger als 48 Stunden
        BuchungService service = new BuchungService(dao, new WorkshopDao());
        GeschaeftsFehler f = assertThrows(GeschaeftsFehler.class, () -> service.stornierenDurchKunde(5, 1));
        assertTrue(f.getMessage().contains("48 Stunden"));
        service.stornierenDurchAdmin(5);                                  // der Geschäftsführer darf
        assertTrue(dao.storniert);
    }

    @Test
    void personenGegenFreiePlaetze() {
        BuchungService service = new BuchungService(new FalscheBuchungen(), new WorkshopDao());
        Termin fastVoll = new Termin(1, LocalDate.now().plusDays(5), LATTE_ART, "14:00 – 16:00", 8);   // 2 frei
        assertNull(service.personenProblem(fastVoll, 2));
        assertEquals("Bitte wähle zwischen 1 und 2 Personen.", service.personenProblem(fastVoll, 3));
        Termin voll = new Termin(1, LocalDate.now().plusDays(5), LATTE_ART, "14:00 – 16:00", 10);
        assertEquals("Dieser Termin ist leider gerade ausgebucht.", service.personenProblem(voll, 1));
    }
}
