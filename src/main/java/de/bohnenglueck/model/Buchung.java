package de.bohnenglueck.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Eine Workshop-Buchung (Tabelle buchung). Name und Adresse erbt sie von Kontaktdaten.
 *
 * Vor dem Bezahlen liegt die Buchung nur in der Session ("offene Buchung").
 * Erst nach der (simulierten) Zahlung wird sie in MySQL gespeichert und bekommt eine Buchungsnummer.
 */
public class Buchung extends Kontaktdaten {

    /** Versionsnummer für die Serialisierung (siehe Vorlesung Kap. 2: Objekte serialisierbar machen). */
    private static final long serialVersionUID = 1L;

    /** Ab so vielen Personen gibt es Gruppenrabatt ... */
    public static final int RABATT_AB_PERSONEN = 4;
    /** ... und zwar so viel Prozent. */
    public static final int RABATT_PROZENT = 10;

    private static final DateTimeFormatter ZEITPUNKT = DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm");

    private int id;
    private String buchungsnummer;
    private Termin termin;           // beim Lesen aus der DB mit Workshop-Daten gefüllt
    private Integer kundeId;         // Integer statt int, weil es auch leer (null) sein darf
    private String anmerkungen = "";
    private int personen;
    private String zahlungsart = "";
    private String zahlungsinfo = "";
    private LocalDateTime gebuchtAm;
    private LocalDateTime storniertAm;   // null = nicht storniert

    /** Bis so viele Stunden vor Beginn kann man selbst stornieren. */
    public static final int STORNO_BIS_STUNDEN = 48;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getBuchungsnummer() { return buchungsnummer; }
    public void setBuchungsnummer(String buchungsnummer) { this.buchungsnummer = buchungsnummer; }
    public Termin getTermin() { return termin; }
    public void setTermin(Termin termin) { this.termin = termin; }
    public Integer getKundeId() { return kundeId; }
    public void setKundeId(Integer kundeId) { this.kundeId = kundeId; }
    public String getAnmerkungen() { return anmerkungen; }
    public void setAnmerkungen(String anmerkungen) { this.anmerkungen = anmerkungen; }
    public int getPersonen() { return personen; }
    public void setPersonen(int personen) { this.personen = personen; }
    public String getZahlungsart() { return zahlungsart; }
    public void setZahlungsart(String zahlungsart) { this.zahlungsart = zahlungsart; }
    public String getZahlungsinfo() { return zahlungsinfo; }
    public void setZahlungsinfo(String zahlungsinfo) { this.zahlungsinfo = zahlungsinfo; }
    public LocalDateTime getGebuchtAm() { return gebuchtAm; }
    public void setGebuchtAm(LocalDateTime gebuchtAm) { this.gebuchtAm = gebuchtAm; }
    public LocalDateTime getStorniertAm() { return storniertAm; }
    public void setStorniertAm(LocalDateTime storniertAm) { this.storniertAm = storniertAm; }
    public boolean isStorniert() { return storniertAm != null; }

    /**
     * Darf der Kunde selbst stornieren? Nur bis 48 Stunden vor Beginn.
     * Ohne lesbare Startzeit zählt 0:00 Uhr am Termintag (also eher strenger).
     */
    public boolean isStornierbar(LocalDateTime jetzt) {
        if (isStorniert() || termin == null) return false;
        java.time.LocalTime start = termin.getStartzeit();
        LocalDateTime beginn = termin.getDatum().atTime(start == null ? java.time.LocalTime.MIDNIGHT : start);
        return jetzt.plusHours(STORNO_BIS_STUNDEN).isBefore(beginn);
    }
    public boolean isStornierbar() { return isStornierbar(LocalDateTime.now()); }

    public String getGebuchtAmText() { return gebuchtAm == null ? "" : gebuchtAm.format(ZEITPUNKT); }

    // ----- Preisberechnung (an EINER Stelle, damit Formular, Bezahlseite und Datenbank immer gleich rechnen) -----

    public double getEinzelpreis() { return termin.getWorkshop().getPreis(); }

    /** 10 % ab 4 Personen, sonst 0. */
    public int getRabattProzent() { return personen >= RABATT_AB_PERSONEN ? RABATT_PROZENT : 0; }

    /** Preis ohne Rabatt: Personen × Einzelpreis. */
    public double getZwischensumme() { return personen * getEinzelpreis(); }

    /** Rabatt in Euro, auf Cent gerundet. */
    public double getRabatt() { return Math.round(getZwischensumme() * getRabattProzent()) / 100.0; }

    /** Endpreis = Zwischensumme minus Rabatt. */
    public double getGesamtpreis() { return Math.round((getZwischensumme() - getRabatt()) * 100) / 100.0; }
    /** Enthaltene Mehrwertsteuer: Workshops sind eine Dienstleistung und kosten den Regelsatz von 19 %. */
    public double getMwst() { return Steuer.enthalten(getGesamtpreis(), Steuer.REGELSATZ); }
}
