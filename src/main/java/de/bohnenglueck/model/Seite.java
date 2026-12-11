package de.bohnenglueck.model;

import java.util.List;

/**
 * Eine Seite einer langen Liste (Blättern im Admin-Bereich).
 * Statt 500 Buchungen auf einmal zu laden, holt die Datenbank nur z. B. 20 (LIMIT/OFFSET).
 *
 * In der JSP: ${seite.eintraege}, ${seite.nummer}, ${seite.anzahlSeiten}
 */
public class Seite<T> {

    private final List<T> eintraege;
    private final int nummer;          // aktuelle Seite, beginnt bei 1
    private final int proSeite;
    private final int gesamt;          // Anzahl ALLER Einträge

    /**
     * @param eintraege die Einträge dieser einen Seite
     * @param nummer Seitennummer ab 1
     * @param proSeite wie viele Einträge eine Seite hat
     * @param gesamt Anzahl aller Einträge (für „Seite 2 von 5“)
     */
    public Seite(List<T> eintraege, int nummer, int proSeite, int gesamt) {
        this.eintraege = eintraege;
        this.nummer = nummer;
        this.proSeite = proSeite;
        this.gesamt = gesamt;
    }

    /** Wandelt die Seitennummer aus der Adresse in einen gültigen Wert um (mindestens 1). */
    public static int nummerAus(String text) {
        try {
            return Math.max(1, Integer.parseInt(text));
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    /** Wie viele Einträge überspringt die Datenbank (OFFSET)? */
    public static int versatz(int nummer, int proSeite) {
        return (Math.max(1, nummer) - 1) * proSeite;
    }

    public List<T> getEintraege() { return eintraege; }
    public int getNummer() { return nummer; }
    public int getGesamt() { return gesamt; }
    public int getAnzahlSeiten() { return Math.max(1, (gesamt + proSeite - 1) / proSeite); }
    public boolean isHatVorherige() { return nummer > 1; }
    public boolean isHatNaechste() { return nummer < getAnzahlSeiten(); }
}
