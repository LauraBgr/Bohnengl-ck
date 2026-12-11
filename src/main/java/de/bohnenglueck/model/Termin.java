package de.bohnenglueck.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

/**
 * Ein konkreter Termin eines Workshops (Tabelle termin).
 * Die freien Plätze werden nicht gespeichert, sondern ausgerechnet:
 * Plätze des Workshops minus Summe aller gebuchten Personen.
 */
public class Termin implements Serializable {

    /** Versionsnummer für die Serialisierung (siehe Vorlesung Kap. 2: Objekte serialisierbar machen). */
    private static final long serialVersionUID = 1L;

    // Formatierer für deutsche Datumsangaben, z. B. "Sa, 08.11." oder "Nov"
    private static final Locale DE = Locale.GERMANY;
    private static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("EE, dd.MM.", DE);
    private static final DateTimeFormatter DATUM_LANG = DateTimeFormatter.ofPattern("EEEE, d. MMMM yyyy", DE);
    private static final DateTimeFormatter TAG = DateTimeFormatter.ofPattern("dd", DE);
    private static final DateTimeFormatter MONAT = DateTimeFormatter.ofPattern("MMM", DE);

    private final int id;
    private final LocalDate datum;
    private final Workshop workshop;
    private final String uhrzeit;
    private final int gebucht;       // so viele Personen haben schon gebucht

    /** @param gebucht so viele Plätze sind schon belegt (stornierte Buchungen zählen nicht) */
    public Termin(int id, LocalDate datum, Workshop workshop, String uhrzeit, int gebucht) {
        this.id = id;
        this.datum = datum;
        this.workshop = workshop;
        this.uhrzeit = uhrzeit;
        this.gebucht = gebucht;
    }

    public int getId() { return id; }
    public LocalDate getDatum() { return datum; }
    public Workshop getWorkshop() { return workshop; }
    public String getUhrzeit() { return uhrzeit; }
    public int getGebucht() { return gebucht; }

    /** Freie Plätze = Plätze des Workshops minus Gebuchte (nie weniger als 0). */
    public int getFreiePlaetze() { return Math.max(0, workshop.getMaxPersonen() - gebucht); }

    /** true, wenn keine Plätze mehr frei sind. In der JSP: ${termin.ausgebucht} */
    public boolean isAusgebucht() { return getFreiePlaetze() == 0; }

    /**
     * true, wenn der Termin schon vorbei ist bzw. schon begonnen hat (dann kann man nicht mehr buchen).
     * Früher zählte nur das Datum: Ein Kurs von 10–13 Uhr war am selben Tag um 15 Uhr noch buchbar.
     * Jetzt zählt am Termintag zusätzlich die Startzeit.
     */
    public boolean isVorbei() {
        LocalDate heute = LocalDate.now();
        if (datum.isBefore(heute)) return true;
        if (datum.isAfter(heute)) return false;
        LocalTime start = getStartzeit();
        // Uhrzeit nicht lesbar? Dann wie früher nur nach dem Datum entscheiden (heute = noch buchbar)
        return start != null && !LocalTime.now().isBefore(start);
    }

    /**
     * Startzeit aus dem Text "10:00 – 13:00" (→ 10:00), oder null, falls nicht lesbar.
     * Das Format ist sicher, weil das AdminServlet beim Anlegen "HH:MM" prüft.
     */
    public LocalTime getStartzeit() {
        if (uhrzeit == null || uhrzeit.length() < 5) return null;
        try {
            return LocalTime.parse(uhrzeit.substring(0, 5));
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Auslastung in Prozent (für den Balken im Admin-Bereich). */
    public int getAuslastung() { return Math.min(100, gebucht * 100 / workshop.getMaxPersonen()); }

    // Fertig formatierte Texte für die JSP (die JSTL kann LocalDate nicht direkt formatieren)
    public String getDatumText() { return datum.format(DATUM); }
    public String getDatumLang() { return datum.format(DATUM_LANG); }
    public String getTag() { return datum.format(TAG); }
    public String getMonat() { return datum.format(MONAT).replace(".", ""); }
}
