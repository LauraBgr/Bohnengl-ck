package de.bohnenglueck.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Eine Anmeldung zum Newsletter (Tabelle newsletter) – JPA-Entity wie in Kap. 10, Folie 16.
 * Double-Opt-in: Erst wenn bestaetigtAm gesetzt ist, bekommt die Adresse den Newsletter.
 */
@Entity
@Table(name = "newsletter")
public class NewsletterAbo implements Serializable {

    /** Versionsnummer für die Serialisierung (siehe Vorlesung Kap. 2: Objekte serialisierbar machen). */
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // MySQL vergibt die Nummer (AUTO_INCREMENT)
    private Integer id;

    private String email;

    /** SHA-256-Hash des Tokens aus dem Bestätigungs- und Abmeldelink (das Token selbst wird nie gespeichert). */
    @Column(name = "token_hash")
    private String tokenHash;

    @Column(name = "bestaetigt_am")
    private LocalDateTime bestaetigtAm;   // null = Link noch nicht angeklickt

    /** JPA braucht einen Konstruktor ohne Parameter, um Objekte aus der Datenbank zu erzeugen. */
    public NewsletterAbo() { }

    /** Neue, noch unbestätigte Anmeldung. */
    public NewsletterAbo(String email, String tokenHash) {
        this.email = email;
        this.tokenHash = tokenHash;
    }

    public Integer getId() { return id; }
    public String getEmail() { return email; }
    public String getTokenHash() { return tokenHash; }
    public void setTokenHash(String tokenHash) { this.tokenHash = tokenHash; }
    public LocalDateTime getBestaetigtAm() { return bestaetigtAm; }
    public void setBestaetigtAm(LocalDateTime bestaetigtAm) { this.bestaetigtAm = bestaetigtAm; }
    public boolean isBestaetigt() { return bestaetigtAm != null; }
}
