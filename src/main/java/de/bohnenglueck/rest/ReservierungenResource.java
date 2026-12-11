package de.bohnenglueck.rest;

import de.bohnenglueck.db.ReservierungDao;
import de.bohnenglueck.model.Reservierung;
import de.bohnenglueck.service.GeschaeftsFehler;
import de.bohnenglueck.service.ReservierungService;
import de.bohnenglueck.util.Eingabe;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import java.net.URI;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

/**
 * Schreibender REST-Service: eine Tischreservierung anlegen (HTTP POST, Vorlesung Kap. 3, Folie 5:
 * „POST – typischerweise zum Anlegen von Datensätzen“).
 *
 *   POST /api/reservierungen      mit JSON im Body → 201 Created, Header Location: /api/reservierungen/TR-…
 *   GET  /api/reservierungen/{nr} → die angelegte Reservierung (ohne persönliche Daten)
 *
 * Kein CSRF-Token nötig: @Consumes(JSON) verlangt den Content-Type application/json. Den kann eine fremde
 * Website im Browser nicht ohne Weiteres schicken (anders als ein normales HTML-Formular).
 */
@Path("/reservierungen")
@Produces(MediaType.APPLICATION_JSON)
public class ReservierungenResource {

    private final ReservierungService service = new ReservierungService();
    private final ReservierungDao reservierungen = new ReservierungDao();

    /** UriInfo: Jersey übergibt die aufgerufene Adresse, daraus bauen wir den Location-Header. */
    @Context
    private UriInfo uri;

    /** POST: JSON-B wandelt den Request-Body in eine ReservierungsAnfrage um; dieselben Regeln wie auf der Website. */
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response anlegen(Daten.ReservierungsAnfrage a) throws GeschaeftsFehler {
        if (a == null) throw new GeschaeftsFehler("Es fehlen die Reservierungsdaten (JSON im Body).");
        Reservierung r = new Reservierung();
        try {
            r.setDatum(LocalDate.parse(a.datum()));
            r.setUhrzeit(LocalTime.parse(a.uhrzeit()));
        } catch (DateTimeParseException | NullPointerException e) {
            throw new GeschaeftsFehler("datum (JJJJ-MM-TT) und uhrzeit (HH:MM) fehlen oder sind ungültig.");
        }
        r.setPersonen(a.personen());
        r.setVorname(text(a.vorname(), 60));
        r.setNachname(text(a.nachname(), 60));
        r.setEmail(text(a.email(), 120));
        r.setTelefon(text(a.telefon(), 40));
        r.setAnmerkungen(text(a.anmerkungen(), 300));
        if (r.getVorname().isEmpty() || r.getNachname().isEmpty()) throw new GeschaeftsFehler("vorname und nachname fehlen.");
        if (!Eingabe.istEmail(r.getEmail())) throw new GeschaeftsFehler("email ist keine gültige E-Mail-Adresse.");
        if (!Eingabe.istTelefon(r.getTelefon())) throw new GeschaeftsFehler("telefon ist keine gültige Telefonnummer.");

        service.reservieren(r);   // prüft Personen, Öffnungszeiten, vergibt den Tisch, schickt die Mail
        // 201 Created + Location: So sagt REST „angelegt, und hier findest du es“ (Kap. 3, Folie 7)
        URI adresse = uri.getAbsolutePathBuilder().path(r.getNummer()).build();
        return Response.created(adresse).entity(Daten.ReservierungsDaten.aus(r)).build();
    }

    /** GET /api/reservierungen/TR-2026-00003 – Stand einer Reservierung (ohne Name, E-Mail, Telefon). */
    @GET
    @Path("/{nummer}")
    public Daten.ReservierungsDaten eine(@PathParam("nummer") String nummer) {
        Reservierung r = nummer.matches("TR-\\d{4}-\\d{5}") ? reservierungen.findeNummer(nummer) : null;
        if (r == null) throw new NotFoundException("Reservierung " + nummer + " gibt es nicht.");
        return Daten.ReservierungsDaten.aus(r);
    }

    /** Wie Eingabe.text: Leerzeichen am Rand weg, zu lange Texte kürzen, nie null. */
    private static String text(String wert, int max) {
        if (wert == null) return "";
        String t = wert.trim();
        return t.length() > max ? t.substring(0, max) : t;
    }
}
