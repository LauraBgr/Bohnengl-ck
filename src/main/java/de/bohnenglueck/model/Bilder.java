package de.bohnenglueck.model;

import jakarta.servlet.ServletContext;
import java.util.List;
import java.util.Set;

/**
 * Hilfsklasse für die Fotos der Website.
 * Alle Fotos liegen lokal im Ordner src/main/webapp/bilder/ und werden mit der WAR-Datei ausgeliefert.
 * Sie stammen ursprünglich von Unsplash (kostenlos nutzbar) und wurden einheitlich zugeschnitten:
 * Produktfotos quadratisch 800 × 800, Team-Fotos 400 × 400.
 * Den gleichen warmen Look bekommen alle Fotos per CSS-Filter (siehe img in css/style.css).
 */
public final class Bilder {

    /** Privater Konstruktor: Diese Klasse hat nur statische Methoden, Objekte davon braucht man nicht. */
    private Bilder() { }   // keine Objekte nötig, nur statische Methoden

    /** Relativer Pfad zu einem Foto, z. B. pfad("team-lena") → "bilder/team-lena.jpg" */
    public static String pfad(String name) {
        return "bilder/" + name + ".jpg";
    }

    /**
     * Alle vorhandenen Fotos als Motiv-Namen (ohne "bilder/" und ".jpg"), alphabetisch –
     * für die Bildauswahl beim Anlegen eines Produkts im Admin-Bereich.
     * Team-Fotos (team-…) und Fotos der Seiten (cafe-…) gehören nicht zu Produkten und fallen weg.
     * In der JSP: ${Bilder.motive(pageContext.servletContext)}
     */
    public static List<String> motive(ServletContext kontext) {
        Set<String> pfade = kontext.getResourcePaths("/bilder/");
        if (pfade == null) return List.of();
        return pfade.stream()
                .filter(p -> p.endsWith(".jpg"))
                .map(p -> p.substring("/bilder/".length(), p.length() - ".jpg".length()))
                .filter(m -> !m.startsWith("team-") && !m.startsWith("cafe-") && !m.equals("hero"))
                .sorted()
                .toList();
    }
}
