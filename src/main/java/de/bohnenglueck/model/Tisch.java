package de.bohnenglueck.model;

import java.io.Serializable;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;

/**
 * Ein Tisch im Café (Tabelle tisch).
 * Die Methode freierTisch enthält die eigentliche Reservierungslogik – ohne Datenbank,
 * damit sie mit JUnit getestet werden kann (siehe ReservierungTest).
 */
public class Tisch implements Serializable {

    /** Versionsnummer für die Serialisierung (siehe Vorlesung Kap. 2: Objekte serialisierbar machen). */
    private static final long serialVersionUID = 1L;

    private final int id;
    private final String name;
    private final int plaetze;
    private final String bereich;

    /** Ein Tisch, wie er in der Tabelle tisch steht. */
    public Tisch(int id, String name, int plaetze, String bereich) {
        this.id = id;
        this.name = name;
        this.plaetze = plaetze;
        this.bereich = bereich;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public int getPlaetze() { return plaetze; }
    public String getBereich() { return bereich; }

    /**
     * Sucht den passenden freien Tisch: groß genug, zu dieser Uhrzeit nicht belegt.
     * Unter den passenden nehmen wir den KLEINSTEN – sonst sitzen zwei Personen am 8er-Tisch,
     * und die Familie danach bekommt keinen Platz mehr.
     *
     * @param belegt alle (nicht stornierten) Reservierungen des Tages
     * @return den Tisch oder null, wenn keiner frei ist
     */
    public static Tisch freierTisch(List<Tisch> tische, List<Reservierung> belegt, LocalTime zeit, int personen) {
        return tische.stream()
                .filter(t -> t.plaetze >= personen)
                .filter(t -> belegt.stream().noneMatch(r -> r.getTischId() == t.id
                        && !r.isStorniert() && Reservierung.ueberschneiden(r.getUhrzeit(), zeit)))
                .min(Comparator.comparingInt(Tisch::getPlaetze).thenComparingInt(Tisch::getId))
                .orElse(null);
    }
}
