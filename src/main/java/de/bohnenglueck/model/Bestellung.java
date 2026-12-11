package de.bohnenglueck.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Eine Shop-Bestellung (Tabellen bestellung + bestellposition). Name und Adresse erbt sie von Kontaktdaten.
 * Wie bei der Workshop-Buchung liegt sie bis zur Zahlung nur in der Session.
 */
public class Bestellung extends Kontaktdaten {

    /** Versionsnummer für die Serialisierung (siehe Vorlesung Kap. 2: Objekte serialisierbar machen). */
    private static final long serialVersionUID = 1L;

    private static final DateTimeFormatter ZEITPUNKT = DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm");

    private int id;
    private String bestellnummer;
    private Integer kundeId;
    private List<Position> positionen = new ArrayList<>();
    private double warenwert;
    private double versand;
    private double gesamtpreis;
    private String zahlungsart = "";
    private String zahlungsinfo = "";
    private LocalDateTime bestelltAm;
    private BestellStatus status = BestellStatus.EINGEGANGEN;
    private String gutscheinCode;      // null = ohne Gutschein
    private double gutscheinRabatt;

    /** Übernimmt Artikel und Preise aus dem Warenkorb. */
    public void uebernehmeWarenkorb(Warenkorb korb) {
        positionen = new ArrayList<>(korb.getPositionen());
        warenwert = korb.getWarenwert();
        versand = korb.getVersand();
        gesamtpreis = korb.getGesamtpreis();
        if (korb.getGutschein() != null && korb.getRabatt() > 0) {
            gutscheinCode = korb.getGutschein().getCode();
            gutscheinRabatt = korb.getRabatt();
        }
    }

    public BestellStatus getStatus() { return status; }
    public void setStatus(BestellStatus status) { this.status = status; }
    public String getGutscheinCode() { return gutscheinCode; }
    public void setGutscheinCode(String gutscheinCode) { this.gutscheinCode = gutscheinCode; }
    public double getGutscheinRabatt() { return gutscheinRabatt; }
    public void setGutscheinRabatt(double gutscheinRabatt) { this.gutscheinRabatt = gutscheinRabatt; }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getBestellnummer() { return bestellnummer; }
    public void setBestellnummer(String bestellnummer) { this.bestellnummer = bestellnummer; }
    public Integer getKundeId() { return kundeId; }
    public void setKundeId(Integer kundeId) { this.kundeId = kundeId; }
    public List<Position> getPositionen() { return positionen; }
    /** Enthaltene Mehrwertsteuer nach Steuersätzen – für Bestätigung und Rechnung (§ 14 UStG). */
    public List<Steuer.Zeile> getSteuern() { return Steuer.aufteilen(positionen, gutscheinRabatt, versand); }
    public double getWarenwert() { return warenwert; }
    public void setWarenwert(double warenwert) { this.warenwert = warenwert; }
    public double getVersand() { return versand; }
    public void setVersand(double versand) { this.versand = versand; }
    public double getGesamtpreis() { return gesamtpreis; }
    public void setGesamtpreis(double gesamtpreis) { this.gesamtpreis = gesamtpreis; }
    public String getZahlungsart() { return zahlungsart; }
    public void setZahlungsart(String zahlungsart) { this.zahlungsart = zahlungsart; }
    public String getZahlungsinfo() { return zahlungsinfo; }
    public void setZahlungsinfo(String zahlungsinfo) { this.zahlungsinfo = zahlungsinfo; }
    public LocalDateTime getBestelltAm() { return bestelltAm; }
    public void setBestelltAm(LocalDateTime bestelltAm) { this.bestelltAm = bestelltAm; }
    public String getBestelltAmText() { return bestelltAm == null ? "" : bestelltAm.format(ZEITPUNKT); }

    /** Anzahl aller Artikel */
    public int getAnzahl() {
        int summe = 0;
        for (Position pos : positionen) summe += pos.getMenge();
        return summe;
    }
}
