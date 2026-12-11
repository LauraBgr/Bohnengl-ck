package de.bohnenglueck.model;

import java.io.Serializable;

/**
 * Name, E-Mail, Telefon und Adresse einer Person.
 * Diese Angaben braucht man an mehreren Stellen: im Kundenkonto, bei der Workshop-Buchung
 * und bei der Shop-Bestellung. Darum stehen sie in einer gemeinsamen Oberklasse,
 * von der Kunde, Buchung und Bestellung erben ("extends Kontaktdaten").
 */
public class Kontaktdaten implements Serializable {

    /** Versionsnummer für die Serialisierung (siehe Vorlesung Kap. 2: Objekte serialisierbar machen). */
    private static final long serialVersionUID = 1L;

    private String vorname = "";
    private String nachname = "";
    private String email = "";
    private String telefon = "";
    private String strasse = "";
    private String hausnummer = "";
    private String plz = "";
    private String ort = "";

    public String getVorname() { return vorname; }
    public void setVorname(String vorname) { this.vorname = vorname; }
    public String getNachname() { return nachname; }
    public void setNachname(String nachname) { this.nachname = nachname; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getTelefon() { return telefon; }
    public void setTelefon(String telefon) { this.telefon = telefon; }
    public String getStrasse() { return strasse; }
    public void setStrasse(String strasse) { this.strasse = strasse; }
    public String getHausnummer() { return hausnummer; }
    public void setHausnummer(String hausnummer) { this.hausnummer = hausnummer; }
    public String getPlz() { return plz; }
    public void setPlz(String plz) { this.plz = plz; }
    public String getOrt() { return ort; }
    public void setOrt(String ort) { this.ort = ort; }

    /** Vor- und Nachname zusammen. In der JSP: ${x.name} */
    public String getName() { return vorname + " " + nachname; }

    /** Adresse in einer Zeile, z. B. "Röstergasse 12, 10115 Berlin". */
    public String getAdresse() { return strasse + " " + hausnummer + ", " + plz + " " + ort; }
}
