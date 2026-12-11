package de.bohnenglueck.model;

import java.io.Serializable;

/** Ein Workshop-Angebot, z. B. „Latte Art“ (Tabelle workshop). */
public class Workshop implements Serializable {

    /** Versionsnummer für die Serialisierung (siehe Vorlesung Kap. 2: Objekte serialisierbar machen). */
    private static final long serialVersionUID = 1L;

    private final int id;
    private final String name;
    private final String beschreibung;
    private final String dauer;
    private final String level;
    private final int maxPersonen;   // Plätze pro Termin, höchstens 10
    private final double preis;      // pro Person

    /** Ein Workshop, wie er in der Tabelle workshop steht. */
    public Workshop(int id, String name, String beschreibung, String dauer, String level, int maxPersonen, double preis) {
        this.id = id;
        this.name = name;
        this.beschreibung = beschreibung;
        this.dauer = dauer;
        this.level = level;
        this.maxPersonen = maxPersonen;
        this.preis = preis;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getBeschreibung() { return beschreibung; }
    public String getDauer() { return dauer; }
    public String getLevel() { return level; }
    public int getMaxPersonen() { return maxPersonen; }
    public double getPreis() { return preis; }
}
