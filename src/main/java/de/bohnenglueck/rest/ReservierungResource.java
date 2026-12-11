package de.bohnenglueck.rest;

import de.bohnenglueck.model.Reservierung;
import de.bohnenglueck.service.GeschaeftsFehler;
import de.bohnenglueck.service.ReservierungService;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * GET /api/reservierung/frei/2026-11-20/4 – freie Uhrzeiten für 4 Personen am 20.11.2026.
 * Die URL beschreibt den Aufruf, wie im Beispiel der Vorlesung: http://server/TR/add/3/4
 */
@Path("/reservierung")
@Produces(MediaType.APPLICATION_JSON)
public class ReservierungResource {

    private final ReservierungService service = new ReservierungService();

    /**
     * @param datum Teil der URL, z. B. 2026-11-20
     * @param personen Teil der URL; Jersey wandelt ihn in eine Zahl um (keine Zahl → 404)
     */
    @GET
    @Path("/frei/{datum}/{personen}")
    public Daten.FreieZeiten frei(@PathParam("datum") String datum, @PathParam("personen") int personen) throws GeschaeftsFehler {
        LocalDate tag = Reservierung.datumAus(datum);
        if (tag == null) throw new GeschaeftsFehler("Das Datum hat nicht das Format JJJJ-MM-TT.");
        // Fehler (falsche Personenzahl, Datum zu weit weg) wirft der Service; der FehlerMapper macht 400 daraus
        return new Daten.FreieZeiten(datum, personen,
                service.freieZeiten(tag, personen).stream().map(LocalTime::toString).toList());
    }
}
