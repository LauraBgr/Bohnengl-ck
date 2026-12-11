package de.bohnenglueck.service;

import de.bohnenglueck.db.ReservierungDao;
import de.bohnenglueck.model.Reservierung;
import de.bohnenglueck.util.Mail;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/** Geschäftsregeln und Ablauf der Tischreservierung. Benutzt von der Website und vom REST-Service. */
public class ReservierungService {

    private final ReservierungDao reservierungen;

    /** Normaler Konstruktor für die Anwendung: arbeitet mit dem echten DAO. */
    public ReservierungService() {
        this(new ReservierungDao());
    }

    /** Konstruktor für Tests (Attrappe statt Datenbank). */
    public ReservierungService(ReservierungDao reservierungen) {
        this.reservierungen = reservierungen;
    }

    /** Freie Uhrzeiten an einem Tag für so viele Personen. */
    public List<LocalTime> freieZeiten(LocalDate tag, int personen) throws GeschaeftsFehler {
        pruefeTagUndPersonen(tag, personen);
        return reservierungen.freieZeiten(tag, personen);
    }

    /** Prüft die Regeln, reserviert den kleinsten passenden Tisch und schickt die Bestätigung. */
    public void reservieren(Reservierung r) throws GeschaeftsFehler {
        pruefeTagUndPersonen(r.getDatum(), r.getPersonen());
        if (!Reservierung.erlaubt(r.getDatum(), r.getUhrzeit(), LocalDateTime.now())) {
            throw new GeschaeftsFehler("Zu dieser Zeit können wir leider nicht reservieren (Öffnungszeiten, halbstündlich).", "uhrzeit");
        }
        try {
            reservierungen.reservieren(r);
        } catch (ReservierungDao.KeinTischFrei e) {
            throw new GeschaeftsFehler("Diese Uhrzeit ist gerade vergeben worden. Bitte wähle eine andere.", "uhrzeit");
        }
        Mail.reservierungBestaetigen(r);
    }

    /** Storno durch den Gast im Kundenkonto: nur eigene Reservierungen und nur, bevor sie beginnt. */
    public Reservierung stornierenDurchKunde(int id, int kundeId) throws GeschaeftsFehler {
        Reservierung r = reservierungen.finde(id);
        if (r == null || r.getKundeId() == null || r.getKundeId() != kundeId) {
            throw new GeschaeftsFehler("Diese Reservierung gibt es in deinem Konto nicht.");
        }
        if (!r.isStornierbar()) throw new GeschaeftsFehler("Diese Reservierung kann nicht mehr storniert werden.");
        reservierungen.stornieren(id, kundeId);
        return r;
    }

    /** Storno durch den Geschäftsführer: jederzeit. */
    public void stornierenDurchAdmin(int id) throws GeschaeftsFehler {
        if (!reservierungen.stornieren(id, null)) throw new GeschaeftsFehler("Diese Reservierung ist schon storniert.");
    }

    /** Gemeinsame Regeln für Website und REST: 1–8 Personen, Datum zwischen heute und in 60 Tagen. */
    private static void pruefeTagUndPersonen(LocalDate tag, int personen) throws GeschaeftsFehler {
        if (personen < 1 || personen > Reservierung.MAX_PERSONEN) {
            throw new GeschaeftsFehler("Online reservieren wir für 1 bis " + Reservierung.MAX_PERSONEN + " Personen. Für größere Gruppen ruf uns gern an.", "personen");
        }
        LocalDate heute = LocalDate.now();
        if (tag == null || tag.isBefore(heute) || tag.isAfter(heute.plusDays(Reservierung.MAX_TAGE_VORAUS))) {
            throw new GeschaeftsFehler("Bitte wähle ein Datum zwischen heute und den nächsten " + Reservierung.MAX_TAGE_VORAUS + " Tagen.", "uhrzeit");
        }
    }
}
