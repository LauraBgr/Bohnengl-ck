package de.bohnenglueck.rest;

import de.bohnenglueck.service.KatalogService;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.util.List;

/** GET /api/termine – kommende Workshop-Termine mit freien Plätzen. */
@Path("/termine")
@Produces(MediaType.APPLICATION_JSON)
public class TerminResource {

    private final KatalogService katalog = new KatalogService();

    /** Alle Termine, die noch nicht begonnen haben, als JSON-Liste. */
    @GET
    public List<Daten.TerminDaten> kommende() {
        return katalog.buchbareTermine().stream().map(Daten.TerminDaten::aus).toList();
    }
}
