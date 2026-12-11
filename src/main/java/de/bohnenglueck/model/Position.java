package de.bohnenglueck.model;

import java.io.Serializable;

/** Eine Zeile im Warenkorb oder in einer Bestellung: Produkt × Menge. */
public class Position implements Serializable {

    /** Versionsnummer für die Serialisierung (siehe Vorlesung Kap. 2: Objekte serialisierbar machen). */
    // 2: Feld mwstSatz kam dazu. Alte gespeicherte Sessions passen dann nicht mehr und werden verworfen,
    // statt mit Steuersatz 0 weiterzulaufen.
    private static final long serialVersionUID = 2L;

    private final int produktId;
    private final String name;
    private final String motiv;      // für das kleine Foto im Warenkorb
    private final double einzelpreis;
    private int menge;
    private final double mwstSatz;  // 7, 19 oder 0 (siehe Steuer.satz)

    /** Eine Zeile mit Name und Preis zum Zeitpunkt des Hinzufügens (spätere Preisänderungen ändern den Warenkorb nicht). */
    public Position(int produktId, String name, String motiv, double einzelpreis, int menge, double mwstSatz) {
        this.produktId = produktId;
        this.name = name;
        this.motiv = motiv;
        this.einzelpreis = einzelpreis;
        this.menge = menge;
        this.mwstSatz = mwstSatz;
    }

    public int getProduktId() { return produktId; }
    public String getName() { return name; }
    public String getMotiv() { return motiv; }
    public double getEinzelpreis() { return einzelpreis; }
    public int getMenge() { return menge; }
    public void setMenge(int menge) { this.menge = menge; }
    public double getMwstSatz() { return mwstSatz; }
    /** Steuersatz als ganze Zahl für die Anzeige („7“ statt „7.0“). */
    public int getMwstText() { return (int) mwstSatz; }

    /** Zeilensumme = Einzelpreis × Menge */
    public double getSumme() { return Math.round(einzelpreis * menge * 100) / 100.0; }
}
