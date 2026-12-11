package de.bohnenglueck.web;

import de.bohnenglueck.model.Kunde;
import de.bohnenglueck.model.Reservierung;
import de.bohnenglueck.service.GeschaeftsFehler;
import de.bohnenglueck.service.ReservierungService;
import de.bohnenglueck.util.Eingabe;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Map;

/**
 * Tischreservierung (Formular reservieren.jsp).
 * Schritt 1 (GET auf der Seite): Datum und Personen wählen → freie Uhrzeiten werden angezeigt.
 * Schritt 2 (POST hierher): Uhrzeit und Kontaktdaten → der ReservierungService prüft die Regeln und vergibt den Tisch.
 */
@WebServlet("/reservieren")
public class ReservierungServlet extends HttpServlet {

    private final ReservierungService service = new ReservierungService();

    /** Verarbeitet Schritt 2 der Reservierung: Uhrzeit und Kontaktdaten. */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Map<String, String> fehler = Eingabe.neueFehlerliste();
        Reservierung r = new Reservierung();
        r.setVorname(Eingabe.text(req, "vorname", 60));
        r.setNachname(Eingabe.text(req, "nachname", 60));
        r.setEmail(Eingabe.text(req, "email", 120));
        r.setTelefon(Eingabe.text(req, "telefon", 40));
        r.setAnmerkungen(Eingabe.text(req, "anmerkungen", 300));
        r.setPersonen(Eingabe.zahl(req, "personen", 0));
        try {
            r.setDatum(LocalDate.parse(Eingabe.text(req, "datum", 10)));
            r.setUhrzeit(LocalTime.parse(Eingabe.text(req, "uhrzeit", 5)));
        } catch (DateTimeParseException e) {
            fehler.put("uhrzeit", "Bitte Datum und Uhrzeit wählen.");
        }

        if (r.getVorname().isEmpty()) fehler.put("vorname", "Bitte gib deinen Vornamen an.");
        if (r.getNachname().isEmpty()) fehler.put("nachname", "Bitte gib deinen Nachnamen an.");
        if (!Eingabe.istEmail(r.getEmail())) fehler.put("email", "Bitte gib eine gültige E-Mail-Adresse an.");
        if (!Eingabe.istTelefon(r.getTelefon())) fehler.put("telefon", "Bitte gib eine Telefonnummer an.");

        Kunde k = (Kunde) req.getSession().getAttribute("kunde");
        if (k != null) r.setKundeId(k.getId());

        // Regeln (Personen, Öffnungszeiten, freier Tisch) prüft der Service
        if (fehler.isEmpty()) {
            try {
                service.reservieren(r);
            } catch (GeschaeftsFehler e) {
                // Der Service sagt, zu welchem Feld der Fehler gehört; die Seite zeigt ihn dort an
                fehler.put(e.getFeld() == null ? "uhrzeit" : e.getFeld(), e.getMessage());
            }
        }
        if (!fehler.isEmpty()) {
            req.setAttribute("fehler", fehler);
            req.getRequestDispatcher("/reservieren.jsp").forward(req, resp);
            return;
        }
        req.getSession().setAttribute("neueReservierung", r);
        Weiterleitung.zu(req, resp, "reservieren.jsp?fertig=1");
    }
}
