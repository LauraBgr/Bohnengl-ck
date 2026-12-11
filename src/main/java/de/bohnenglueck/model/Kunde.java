package de.bohnenglueck.model;

/**
 * Ein registriertes Kundenkonto (Tabelle kunde). Name und Adresse erbt es von Kontaktdaten.
 * Das Passwort steht hier absichtlich NICHT drin – es bleibt als Hash in der Datenbank.
 * Das eingeloggte Kundenobjekt liegt in der Session: ${sessionScope.kunde}
 */
public class Kunde extends Kontaktdaten {

    /** Versionsnummer für die Serialisierung (siehe Vorlesung Kap. 2: Objekte serialisierbar machen). */
    private static final long serialVersionUID = 1L;

    private int id;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
}
