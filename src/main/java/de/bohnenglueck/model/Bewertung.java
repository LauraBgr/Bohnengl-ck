package de.bohnenglueck.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Eine Sternebewertung zu einem Produkt (Tabelle bewertung). */
public class Bewertung implements Serializable {

    /** Versionsnummer für die Serialisierung (siehe Vorlesung Kap. 2: Objekte serialisierbar machen). */
    private static final long serialVersionUID = 1L;

    private static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final String name;
    private final int sterne;        // 1 bis 5
    private final String text;
    private final LocalDateTime erstelltAm;
    // Nur für die Freigabe im Admin-Bereich gefüllt
    private int id;
    private int produktId;
    private String produktName = "";

    /** Eine Bewertung, wie sie aus der Datenbank kommt. */
    public Bewertung(String name, int sterne, String text, LocalDateTime erstelltAm) {
        this.name = name;
        this.sterne = sterne;
        this.text = text;
        this.erstelltAm = erstelltAm;
    }

    public String getName() { return name; }
    public int getSterne() { return sterne; }
    public String getText() { return text; }
    public String getDatum() { return erstelltAm.format(DATUM); }
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getProduktId() { return produktId; }
    public void setProduktId(int produktId) { this.produktId = produktId; }
    public String getProduktName() { return produktName; }
    public void setProduktName(String produktName) { this.produktName = produktName; }

}
