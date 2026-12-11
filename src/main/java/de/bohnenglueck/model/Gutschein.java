package de.bohnenglueck.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Ein Gutscheincode (Tabelle gutschein): entweder Prozent ODER fester Betrag.
 * Die Rechenlogik steht hier im Model, damit sie ohne Datenbank getestet werden kann
 * (siehe GutscheinTest).
 *
 * JPA-Entity (Vorlesung Kap. 10, Folien 15–20): Die Annotationen sagen Hibernate, welche Tabelle und
 * welche Spalten zu welchen Feldern gehören. Gelesen und gespeichert wird über den EntityManager
 * (db/GutscheinDao) – ohne eine einzige Zeile SQL und ohne ResultSet. Felder ohne @Column heißen in
 * der Tabelle genauso wie in Java.
 */
@Entity
@Table(name = "gutschein")
public class Gutschein implements Serializable {

    /** Versionsnummer für die Serialisierung (siehe Vorlesung Kap. 2: Objekte serialisierbar machen). */
    private static final long serialVersionUID = 1L;

    @Id                                   // Primärschlüssel
    private String code;
    private Integer prozent;          // z. B. 10 für 10 %, sonst null
    private Double betrag;            // z. B. 5.0 für 5 €, sonst null
    private double mindestwert;
    @Column(name = "gueltig_bis")
    private LocalDate gueltigBis;     // null = unbegrenzt
    @Column(name = "max_einloesungen")
    private Integer maxEinloesungen;  // null = beliebig oft
    private int eingeloest;
    private boolean aktiv = true;
    // Setzt MySQL selbst (DEFAULT CURRENT_TIMESTAMP) – darum schreibt Hibernate die Spalte nie
    @Column(name = "erstellt_am", insertable = false, updatable = false)
    private LocalDateTime erstelltAm;

    /**
     * Prüft, ob der Gutschein für diesen Warenwert eingelöst werden kann.
     * @return null, wenn alles passt, sonst ein Satz, der erklärt, warum nicht
     */
    public String pruefen(double warenwert, LocalDate heute) {
        if (!aktiv) return "Dieser Gutschein ist nicht mehr gültig.";
        if (gueltigBis != null && heute.isAfter(gueltigBis)) return "Dieser Gutschein ist abgelaufen.";
        if (maxEinloesungen != null && eingeloest >= maxEinloesungen) return "Dieser Gutschein wurde schon zu oft eingelöst.";
        if (warenwert < mindestwert) {
            return String.format("Dieser Gutschein gilt ab einem Warenwert von %.2f €.", mindestwert).replace('.', ',');
        }
        return null;
    }

    /** Rabatt in Euro für einen Warenwert. Nie mehr als der Warenwert selbst. */
    public double rabattFuer(double warenwert) {
        double rabatt = prozent != null ? warenwert * prozent / 100.0 : betrag;
        return Math.round(Math.min(rabatt, warenwert) * 100) / 100.0;
    }

    /** Kurzbeschreibung, z. B. "10 %" oder "5,00 €". */
    public String getWert() {
        return prozent != null ? prozent + " %" : String.format("%.2f €", betrag).replace('.', ',');
    }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public Integer getProzent() { return prozent; }
    public void setProzent(Integer prozent) { this.prozent = prozent; }
    public Double getBetrag() { return betrag; }
    public void setBetrag(Double betrag) { this.betrag = betrag; }
    public double getMindestwert() { return mindestwert; }
    public void setMindestwert(double mindestwert) { this.mindestwert = mindestwert; }
    public LocalDate getGueltigBis() { return gueltigBis; }
    public void setGueltigBis(LocalDate gueltigBis) { this.gueltigBis = gueltigBis; }
    public Integer getMaxEinloesungen() { return maxEinloesungen; }
    public void setMaxEinloesungen(Integer maxEinloesungen) { this.maxEinloesungen = maxEinloesungen; }
    public int getEingeloest() { return eingeloest; }
    public void setEingeloest(int eingeloest) { this.eingeloest = eingeloest; }
    public boolean isAktiv() { return aktiv; }
    public void setAktiv(boolean aktiv) { this.aktiv = aktiv; }
    /** Ablaufdatum für die Anzeige, z. B. „31.12.2026“, oder „unbegrenzt“. */
    public String getGueltigBisText() {
        return gueltigBis == null ? "unbegrenzt" : String.format("%02d.%02d.%d", gueltigBis.getDayOfMonth(), gueltigBis.getMonthValue(), gueltigBis.getYear());
    }
}
