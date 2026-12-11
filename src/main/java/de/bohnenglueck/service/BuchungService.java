package de.bohnenglueck.service;

import de.bohnenglueck.db.BuchungDao;
import de.bohnenglueck.db.WorkshopDao;
import de.bohnenglueck.model.Buchung;
import de.bohnenglueck.model.Termin;
import de.bohnenglueck.util.Mail;
import java.time.LocalDateTime;
import java.util.logging.Logger;

/**
 * Geschäftsregeln und Ablauf der Workshop-Buchung:
 * Termin buchbar? Genug Plätze? Speichern (Transaktion im DAO), Bestätigung, Stornierung mit Frist.
 */
public class BuchungService {

    private static final Logger LOG = Logger.getLogger(BuchungService.class.getName());

    private final BuchungDao buchungen;
    private final WorkshopDao workshops;

    /** Normaler Konstruktor für die Anwendung: arbeitet mit den echten DAOs. */
    public BuchungService() {
        this(new BuchungDao(), new WorkshopDao());
    }

    /** Konstruktor für Tests: Man kann „Attrappen“ statt der echten DAOs übergeben (siehe BuchungServiceTest). */
    public BuchungService(BuchungDao buchungen, WorkshopDao workshops) {
        this.buchungen = buchungen;
        this.workshops = workshops;
    }

    /** Liefert den Termin, wenn er existiert und noch nicht begonnen hat. */
    public Termin buchbarerTermin(int terminId) throws GeschaeftsFehler {
        Termin t = workshops.findeTermin(terminId);
        if (t == null) throw new GeschaeftsFehler("Diesen Termin gibt es nicht.");
        if (t.isVorbei()) throw new GeschaeftsFehler("Dieser Termin hat schon begonnen und kann nicht mehr gebucht werden.");
        return t;
    }

    /** Prüft die Personenzahl gegen die freien Plätze. @return Meldung für das Formular, oder null wenn alles passt */
    public String personenProblem(Termin termin, int personen) {
        if (termin.isAusgebucht()) return "Dieser Termin ist leider gerade ausgebucht.";
        if (personen < 1 || personen > termin.getFreiePlaetze()) {
            return "Bitte wähle zwischen 1 und " + termin.getFreiePlaetze() + " Personen.";
        }
        return null;
    }

    /**
     * Speichert eine bezahlte Buchung und verschickt die Bestätigung.
     * Hat der Termin inzwischen begonnen oder sind die Plätze weg, wird nichts gespeichert.
     */
    public void buchen(Buchung b) throws GeschaeftsFehler {
        if (b.getTermin().isVorbei()) {
            throw new GeschaeftsFehler("Dieser Termin hat inzwischen begonnen und kann nicht mehr gebucht werden. Es wurde nichts berechnet.");
        }
        try {
            buchungen.speichern(b);
        } catch (BuchungDao.NichtGenugPlaetze e) {
            throw new GeschaeftsFehler(e.getFrei() == 0
                    ? "Schade, dieser Termin wurde gerade ausgebucht. Es wurde nichts berechnet."
                    : "Inzwischen " + (e.getFrei() == 1 ? "ist nur noch 1 Platz" : "sind nur noch " + e.getFrei() + " Plätze")
                      + " frei. Bitte passe die Personenzahl an. Es wurde nichts berechnet.");
        }
        Mail.buchungBestaetigen(b);
    }

    /** Storno durch den Kunden: nur eigene Buchungen, nur bis 48 Stunden vor Beginn. */
    public Buchung stornierenDurchKunde(int buchungId, int kundeId) throws GeschaeftsFehler {
        Buchung b = buchungen.finde(buchungId);
        if (b == null || b.getKundeId() == null || b.getKundeId() != kundeId) {
            throw new GeschaeftsFehler("Diese Buchung gibt es in deinem Konto nicht.");
        }
        if (!b.isStornierbar(LocalDateTime.now())) {
            throw new GeschaeftsFehler(b.isStorniert() ? "Diese Buchung ist schon storniert."
                    : "Diese Buchung kann nicht mehr storniert werden (nur bis " + Buchung.STORNO_BIS_STUNDEN + " Stunden vor Beginn). Bitte ruf uns an.");
        }
        return stornieren(b, kundeId);
    }

    /** Storno durch den Geschäftsführer: jederzeit, solange der Termin nicht vorbei ist. */
    public Buchung stornierenDurchAdmin(int buchungId) throws GeschaeftsFehler {
        Buchung b = buchungen.finde(buchungId);
        if (b == null || b.isStorniert()) throw new GeschaeftsFehler("Diese Buchung ist schon storniert oder existiert nicht.");
        return stornieren(b, null);
    }

    /** Gemeinsamer Teil beider Stornoarten: in der Datenbank markieren und Bestätigung schicken. */
    private Buchung stornieren(Buchung b, Integer kundeId) throws GeschaeftsFehler {
        if (!buchungen.stornieren(b.getId(), kundeId)) {
            throw new GeschaeftsFehler("Diese Buchung ist schon storniert.");
        }
        LOG.info("Storno " + b.getBuchungsnummer() + (kundeId == null ? " durch Admin" : " durch Kunde"));
        Mail.stornoBestaetigen(b);
        return b;
    }
}
