package de.bohnenglueck.rest;

import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;
import java.util.Map;
import java.util.Set;

/**
 * Allgemeine Konfiguration des REST-Kontexts (Vorlesung Kap. 9, Folie 6).
 * Alle REST-Services sind damit unter http://localhost:8080/bohnenglueck/api/… erreichbar.
 *
 * Jersey findet diese Klasse beim Start von selbst (Servlet-3.0-Mechanismus) und richtet ein
 * eigenes Servlet für /api/* ein – in der web.xml muss dafür nichts stehen.
 */
@ApplicationPath("/api")
public class RestKonfiguration extends Application {

    /** Die Ressourcen und Fehlerbehandler werden hier ausdrücklich aufgezählt (statt automatisch gesucht). */
    @Override
    public Set<Class<?>> getClasses() {
        return Set.of(UebersichtResource.class, ProduktResource.class, TerminResource.class,
                ReservierungResource.class, ReservierungenResource.class, AdminBestellungResource.class, FehlerMapper.class);
    }

    /**
     * Fehler wie 404 als JSON-Antwort zurückgeben, statt Tomcat die HTML-Fehlerseite (404.jsp) zeigen zu lassen.
     * Ein REST-Client erwartet JSON, keine Webseite.
     */
    @Override
    public Map<String, Object> getProperties() {
        return Map.of("jersey.config.server.response.setStatusOverSendError", true);
    }
}
