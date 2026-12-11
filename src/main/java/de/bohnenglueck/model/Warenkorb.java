package de.bohnenglueck.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Der Warenkorb eines Besuchers. Er liegt in der Session (${sessionScope.warenkorb}),
 * also auf dem Server – jeder Besucher hat seinen eigenen, solange der Browser offen ist.
 */
public class Warenkorb implements Serializable {

    /** Versionsnummer für die Serialisierung (siehe Vorlesung Kap. 2: Objekte serialisierbar machen). */
    private static final long serialVersionUID = 1L;

    /** Ab diesem Warenwert ist der Versand kostenlos. */
    public static final double VERSANDFREI_AB = 30.0;
    /** Versandkosten darunter. */
    public static final double VERSANDKOSTEN = 4.90;
    /** Mehr als so viele Stück eines Artikels kann man nicht auf einmal bestellen. */
    public static final int MAX_MENGE = 20;

    private final List<Position> positionen = new ArrayList<>();
    private Gutschein gutschein;       // eingegebener Gutscheincode, oder null

    public List<Position> getPositionen() { return positionen; }
    public boolean isLeer() { return positionen.isEmpty(); }

    /** Legt ein Produkt hinein. Ist es schon drin, wird nur die Menge erhöht. */
    public void hinzufuegen(Produkt p, int menge) {
        for (Position pos : positionen) {
            if (pos.getProduktId() == p.getId()) {
                pos.setMenge(Math.min(MAX_MENGE, pos.getMenge() + menge));
                return;
            }
        }
        positionen.add(new Position(p.getId(), p.getName(), p.getMotiv(), p.getPreis(), Math.min(MAX_MENGE, menge),
                Steuer.satz(p.getKategorie(), p.getMotiv())));
    }

    /** Setzt die Menge neu. Menge 0 (oder weniger) entfernt den Artikel. */
    public void aendern(int produktId, int menge) {
        if (menge <= 0) {
            entfernen(produktId);
            return;
        }
        for (Position pos : positionen) {
            if (pos.getProduktId() == produktId) {
                pos.setMenge(Math.min(MAX_MENGE, menge));
            }
        }
    }

    /** Nimmt einen Artikel ganz aus dem Warenkorb. */
    public void entfernen(int produktId) {
        // removeIf mit Lambda-Ausdruck: entfernt alle Positionen, auf die die Bedingung zutrifft
        positionen.removeIf(pos -> pos.getProduktId() == produktId);
    }

    /** Nach einer Bestellung: alle Artikel und den Gutschein entfernen. */
    public void leeren() {
        positionen.clear();
        gutschein = null;
    }

    // ---------- Gutschein ----------

    public Gutschein getGutschein() { return gutschein; }
    public void setGutschein(Gutschein gutschein) { this.gutschein = gutschein; }

    /**
     * Warum gilt der Gutschein gerade nicht (z. B. Mindestwert unterschritten)? null = er gilt.
     * Wird bei jeder Anzeige neu geprüft, weil sich der Warenkorb ändern kann.
     */
    public String getGutscheinProblem() {
        return gutschein == null ? null : gutschein.pruefen(getWarenwert(), java.time.LocalDate.now());
    }

    /** Rabatt in Euro (0, wenn kein oder kein gültiger Gutschein). */
    public double getRabatt() {
        if (gutschein == null || getGutscheinProblem() != null) return 0;
        return gutschein.rabattFuer(getWarenwert());
    }

    /** Anzahl aller Artikel (für das Symbol oben im Menü). */
    public int getAnzahl() {
        int summe = 0;
        for (Position pos : positionen) summe += pos.getMenge();
        return summe;
    }

    /** Summe aller Positionen, auf Cent gerundet (double rechnet sonst z. B. 0.1 + 0.2 = 0.30000000000000004). */
    public double getWarenwert() {
        double summe = 0;
        for (Position pos : positionen) summe += pos.getSumme();
        return Math.round(summe * 100) / 100.0;
    }

    public double getVersand() { return isLeer() || getWarenwert() >= VERSANDFREI_AB ? 0 : VERSANDKOSTEN; }
    /** Versandkosten richten sich nach dem Warenwert VOR dem Gutschein. */
    public double getGesamtpreis() { return Math.round((getWarenwert() - getRabatt() + getVersand()) * 100) / 100.0; }

    /** Wie viel fehlt noch bis zum kostenlosen Versand? */
    /** Enthaltene Mehrwertsteuer, aufgeteilt nach Steuersätzen (für die Zusammenfassung im Warenkorb). */
    public java.util.List<Steuer.Zeile> getSteuern() { return Steuer.aufteilen(positionen, getRabatt(), getVersand()); }

    public double getFehltBisVersandfrei() { return Math.max(0, Math.round((VERSANDFREI_AB - getWarenwert()) * 100) / 100.0); }
}
