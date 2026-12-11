package de.bohnenglueck.rest;

import de.bohnenglueck.model.Produkt;
import de.bohnenglueck.service.KatalogService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import java.util.List;

/**
 * REST-Service für die Produkte (Vorlesung Kap. 9, Folien 6 und 7).
 *   GET /api/produkte                → Liste als JSON
 *   GET /api/produkte?kategorie=bohnen&suche=nuss
 *   GET /api/produkte/7              → ein Produkt, oder 404
 *
 * Auch dieser Service ist nur ein Protokoll-Adapter: Die Regel „nur sichtbare Produkte“ steht im
 * KatalogService – dieselbe Klasse, die die Website benutzt.
 */
@Path("/produkte")
@Produces(MediaType.APPLICATION_JSON)
public class ProduktResource {

    private final KatalogService katalog = new KatalogService();

    /** @Context: Jersey übergibt hier den HTTP-Request (für den Pfad der Anwendung in den Bild-Adressen). */
    @Context
    private HttpServletRequest request;

    /** GET /api/produkte – @QueryParam liest ?kategorie=… und ?suche=… (fehlen sie, kommt null bzw. alles). */
    @GET
    public List<Daten.ProduktDaten> alle(@QueryParam("kategorie") String kategorie, @QueryParam("suche") String suche) {
        return katalog.produkte(suche, kategorie).stream()
                .map(p -> Daten.ProduktDaten.aus(p, request.getContextPath()))
                .toList();
    }

    /** @PathParam holt den Teil {id} aus der URL; Jersey wandelt ihn selbst in eine Zahl um. */
    @GET
    @Path("/{id}")
    public Daten.ProduktDaten eines(@PathParam("id") int id) {
        Produkt p = katalog.produkt(id);
        if (p == null) throw new NotFoundException("Produkt " + id + " gibt es nicht.");
        return Daten.ProduktDaten.aus(p, request.getContextPath());
    }
}
