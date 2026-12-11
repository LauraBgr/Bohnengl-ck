package de.bohnenglueck.rest;

import de.bohnenglueck.model.Produkt;
import de.bohnenglueck.model.Termin;
import java.util.List;

/**
 * Datenobjekte, die der REST-Service als JSON ausliefert („Value-Objekte“, Vorlesung Kap. 4, Folie 21).
 *
 * Warum nicht einfach Produkt direkt zurückgeben? Dann wäre das JSON an die interne Java-Klasse gekoppelt:
 * Jedes neue Feld (z. B. „aktiv“) würde sofort nach außen sichtbar. So legen wir genau fest, was ein
 * Client bekommt. Ein record ist eine kurze Schreibweise für eine unveränderliche Datenklasse mit Gettern;
 * JSON-B macht aus jedem Feld eine JSON-Eigenschaft.
 */
public final class Daten {

    /** Nur ein Behälter für die records unten, keine Objekte. */
    private Daten() { }

    /** Ein Produkt im JSON von /api/produkte. */
    public record ProduktDaten(int id, String name, String kategorie, String beschreibung, double preis,
                               String preisZusatz, String herkunft, int roestgrad, String etikett,
                               double sterne, int bewertungen, String bild) {
        /**
         * Übersetzt ein Produkt in das JSON-Format.
         * @param kontext Pfad der Anwendung (z. B. /bohnenglueck), damit die Bild-Adresse vollständig ist
         */
        static ProduktDaten aus(Produkt p, String kontext) {
            return new ProduktDaten(p.getId(), p.getName(), p.getKategorie(), p.getBeschreibung(), p.getPreis(),
                    p.getPreisZusatz(), p.getHerkunft(), p.getRoestgrad(), p.getEtikett(),
                    Math.round(p.getSterne() * 10) / 10.0, p.getAnzahlBewertungen(),
                    kontext + "/bilder/" + p.getMotiv() + ".jpg");
        }
    }

    /** Ein Workshop-Termin im JSON von /api/termine. */
    public record TerminDaten(int id, String workshop, String datum, String uhrzeit, double preis,
                              int plaetze, int frei, boolean ausgebucht) {
        /** Übersetzt einen Termin in das JSON-Format. */
        static TerminDaten aus(Termin t) {
            return new TerminDaten(t.getId(), t.getWorkshop().getName(), t.getDatum().toString(), t.getUhrzeit(),
                    t.getWorkshop().getPreis(), t.getWorkshop().getMaxPersonen(), t.getFreiePlaetze(), t.isAusgebucht());
        }
    }

    /** Antwort von /api/reservierung/frei/… */
    public record FreieZeiten(String datum, int personen, List<String> zeiten) { }

    /** Ein Eintrag der Übersicht unter /api. */
    public record Endpunkt(String methode, String pfad, String beschreibung) { }

    /** Antwort von /api. */
    public record Uebersicht(String anwendung, String version, boolean jetztGeoeffnet, List<Endpunkt> endpunkte) { }

    /**
     * Eingehende Daten für POST /api/reservierungen. JSON-B wandelt den JSON-Text des Requests
     * automatisch in dieses record um (in die andere Richtung als bei den Antworten).
     */
    public record ReservierungsAnfrage(String datum, String uhrzeit, int personen, String vorname, String nachname,
                                       String email, String telefon, String anmerkungen) { }

    /** Antwort auf eine neue Reservierung. Ohne Name und E-Mail: Diese Daten gibt der Service nicht zurück. */
    public record ReservierungsDaten(String nummer, String datum, String uhrzeit, String bis, int personen,
                                     String tisch, boolean storniert) {
        /** Übersetzt eine Reservierung in das JSON-Format (ohne Name, E-Mail und Telefon). */
        static ReservierungsDaten aus(de.bohnenglueck.model.Reservierung r) {
            return new ReservierungsDaten(r.getNummer(), r.getDatum().toString(), r.getUhrzeitText(), r.getBisText(),
                    r.getPersonen(), r.getTischName(), r.isStorniert());
        }
    }

    /** Eine Bestellung für die Admin-Schnittstelle (mit Kundendaten – nur nach Anmeldung). */
    public record BestellDaten(int id, String bestellnummer, String bestelltAm, String status, String kunde,
                               String email, double gesamtpreis, int artikel) {
        /** Übersetzt eine Bestellung in das JSON-Format der Admin-Schnittstelle. */
        static BestellDaten aus(de.bohnenglueck.model.Bestellung b) {
            return new BestellDaten(b.getId(), b.getBestellnummer(), b.getBestelltAmText(), b.getStatus().getSchluessel(),
                    b.getName(), b.getEmail(), b.getGesamtpreis(), b.getAnzahl());
        }
    }

    /** Eingehende Daten für PUT /api/admin/bestellungen/{id}/status, z. B. {"status":"versendet"} */
    public record StatusAenderung(String status) { }

    /** Fehlerantwort, z. B. {"status":404,"meldung":"…"} */
    public record Fehler(int status, String meldung) { }
}
