package de.bohnenglueck.rest;

import de.bohnenglueck.db.BestellungDao;
import de.bohnenglueck.model.Bestellung;
import de.bohnenglueck.service.BestellService;
import de.bohnenglueck.service.GeschaeftsFehler;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.SecurityContext;
import java.util.List;
import java.util.logging.Logger;

/**
 * Geschützte Admin-Schnittstelle (nur mit HTTP Basic Auth über HTTPS, siehe BasicAuthFilter und web.xml).
 *
 *   GET /api/admin/bestellungen?status=eingegangen  → Bestellungen mit Kundendaten
 *   PUT /api/admin/bestellungen/5/status            mit {"status":"versendet"} → ändert den Status
 *
 * PUT statt POST: PUT „modifiziert oder ersetzt einen einzelnen Datensatz“ (Kap. 3, Folie 5) und darf
 * beliebig oft wiederholt werden – zweimal „versendet“ setzen ändert nichts mehr.
 */
@Path("/admin/bestellungen")
@Produces(MediaType.APPLICATION_JSON)
public class AdminBestellungResource {

    private static final Logger LOG = Logger.getLogger(AdminBestellungResource.class.getName());

    private final BestellungDao bestellungen = new BestellungDao();
    private final BestellService service = new BestellService();

    /** SecurityContext: kennt den angemeldeten Benutzer (kommt aus dem BasicAuthFilter). */
    @Context
    private SecurityContext sicherheit;

    /** Alle Bestellungen (erste Seite), optional nach Status gefiltert. */
    @GET
    public List<Daten.BestellDaten> liste(@QueryParam("status") String status) {
        return bestellungen.seite(status == null ? "" : status, 1).getEintraege().stream().map(Daten.BestellDaten::aus).toList();
    }

    /** Status einer Bestellung ändern; bei „versendet“ geht die Versandmail raus (BestellService). */
    @PUT
    @Path("/{id}/status")
    @Consumes(MediaType.APPLICATION_JSON)
    public Daten.BestellDaten statusSetzen(@PathParam("id") int id, Daten.StatusAenderung aenderung) throws GeschaeftsFehler {
        if (aenderung == null) throw new GeschaeftsFehler("Es fehlt {\"status\":\"…\"} im Body.");
        service.statusAendern(id, aenderung.status());
        Bestellung b = bestellungen.finde(id);
        if (b == null) throw new NotFoundException("Bestellung " + id + " gibt es nicht.");
        LOG.info("REST: " + sicherheit.getUserPrincipal().getName() + " setzt Bestellung " + id + " auf " + aenderung.status());
        return Daten.BestellDaten.aus(b);
    }
}
