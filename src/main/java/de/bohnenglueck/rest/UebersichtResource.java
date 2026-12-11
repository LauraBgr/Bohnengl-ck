package de.bohnenglueck.rest;

import de.bohnenglueck.model.Sortiment;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.util.List;

/** GET /api – Einstieg: Welche Services gibt es? (Ein REST-Service hat keinen festen Vertrag, siehe Folie 4.) */
@Path("/")
@Produces(MediaType.APPLICATION_JSON)
public class UebersichtResource {

    /** Liste der Endpunkte. Das ersetzt eine Schnittstellenbeschreibung, die es bei REST nicht automatisch gibt. */
    @GET
    public Daten.Uebersicht uebersicht() {
        return new Daten.Uebersicht("Café Bohnenglück", "1.0", new Sortiment().isGeoeffnet(), List.of(
                new Daten.Endpunkt("GET", "/api/produkte", "Alle Produkte im Shop. Optional ?kategorie=bohnen|abo|zubehoer|merch und ?suche=…"),
                new Daten.Endpunkt("GET", "/api/produkte/{id}", "Ein Produkt"),
                new Daten.Endpunkt("GET", "/api/termine", "Kommende Workshop-Termine mit freien Plätzen"),
                new Daten.Endpunkt("GET", "/api/reservierung/frei/{datum}/{personen}", "Freie Uhrzeiten für eine Tischreservierung, Datum im Format JJJJ-MM-TT"),
                new Daten.Endpunkt("POST", "/api/reservierungen", "Tisch reservieren. JSON: datum, uhrzeit, personen, vorname, nachname, email, telefon, anmerkungen → 201 Created"),
                new Daten.Endpunkt("GET", "/api/reservierungen/{nummer}", "Stand einer Reservierung (ohne persönliche Daten)"),
                new Daten.Endpunkt("GET", "/api/admin/bestellungen", "Bestellungen mit Kundendaten – nur mit HTTP Basic Auth über HTTPS"),
                new Daten.Endpunkt("PUT", "/api/admin/bestellungen/{id}/status", "Bestellstatus ändern, JSON {\"status\":\"versendet\"} – nur mit HTTP Basic Auth über HTTPS")));
    }
}
