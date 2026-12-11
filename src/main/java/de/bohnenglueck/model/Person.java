package de.bohnenglueck.model;

import java.io.Serializable;

/** Ein Teammitglied für die Seite „Über uns“. */
public class Person implements Serializable {

    /** Versionsnummer für die Serialisierung (siehe Vorlesung Kap. 2: Objekte serialisierbar machen). */
    private static final long serialVersionUID = 1L;

    private final String name;
    private final String text;
    private final String bildId;   // Dateiname ohne Endung, z. B. "team-lena"

    /** @param bildId Name des Fotos in bilder/ ohne .jpg */
    public Person(String name, String text, String bildId) {
        this.name = name;
        this.text = text;
        this.bildId = bildId;
    }

    public String getName() { return name; }
    public String getText() { return text; }
    public String getBild() { return Bilder.pfad(bildId); }
}
