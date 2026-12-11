package de.bohnenglueck.rest;

import de.bohnenglueck.db.DatenbankFehler;
import de.bohnenglueck.service.GeschaeftsFehler;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Wandelt Exceptions in eine JSON-Antwort mit passendem HTTP-Statuscode um (Vorlesung Kap. 3, Folie 7):
 *   GeschaeftsFehler        → 400 Bad Request   (z. B. 12 Personen, Datum in der Vergangenheit)
 *   NotFoundException usw.  → 404, 405 …        (Status kommt aus der Exception)
 *   DatenbankFehler         → 503 Service Unavailable (MySQL läuft nicht)
 *   alles andere            → 500 Internal Server Error
 */
@Provider
public class FehlerMapper implements ExceptionMapper<Exception> {

    private static final Logger LOG = Logger.getLogger(FehlerMapper.class.getName());

    /** Wird von Jersey für jede Exception aus einer Ressource aufgerufen und baut die JSON-Antwort. */
    @Override
    public Response toResponse(Exception e) {
        int status;
        String meldung;
        if (e instanceof GeschaeftsFehler) {
            status = 400;
            meldung = e.getMessage();
        } else if (e instanceof WebApplicationException w) {
            status = w.getResponse().getStatus();
            meldung = e.getMessage();
        } else if (e instanceof DatenbankFehler) {
            status = 503;
            meldung = "Die Datenbank ist gerade nicht erreichbar.";
            LOG.log(Level.WARNING, "REST: Datenbank nicht erreichbar", e);
        } else {
            status = 500;
            meldung = "Interner Fehler.";
            LOG.log(Level.SEVERE, "REST: unerwarteter Fehler", e);
        }
        return Response.status(status).type(MediaType.APPLICATION_JSON).entity(new Daten.Fehler(status, meldung)).build();
    }
}
