package de.bohnenglueck.model;

import java.io.Serializable;
import java.util.List;

/** Eine Kategorie der Speisekarte (z. B. „Kaffee“) mit ihren Produkten. */
public class Kategorie implements Serializable {

    /** Versionsnummer für die Serialisierung (siehe Vorlesung Kap. 2: Objekte serialisierbar machen). */
    private static final long serialVersionUID = 1L;

    private final String id;       // wird in der JSP als HTML-id für Anker-Links benutzt (#kaffee)
    private final String titel;
    private final List<Produkt> produkte;

    /** @param id Anker in der Seite (z. B. „kaffee“ für speisekarte.jsp#kaffee) */
    public Kategorie(String id, String titel, List<Produkt> produkte) {
        this.id = id;
        this.titel = titel;
        this.produkte = produkte;
    }

    public String getId() { return id; }
    public String getTitel() { return titel; }
    public List<Produkt> getProdukte() { return produkte; }
}
