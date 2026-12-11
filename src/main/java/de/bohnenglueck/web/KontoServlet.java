package de.bohnenglueck.web;

import de.bohnenglueck.db.KundeDao;
import de.bohnenglueck.model.Buchung;
import de.bohnenglueck.model.Reservierung;
import de.bohnenglueck.service.BuchungService;
import de.bohnenglueck.service.GeschaeftsFehler;
import de.bohnenglueck.service.ReservierungService;
import de.bohnenglueck.model.Kunde;
import de.bohnenglueck.util.Eingabe;
import de.bohnenglueck.util.LoginSchutz;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Kundenkonto: Registrieren, Einloggen, Ausloggen und Daten ändern (Formulare auf konto.jsp).
 * Das Formularfeld "aktion" sagt, was passieren soll.
 */
@WebServlet("/konto")
public class KontoServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(KontoServlet.class.getName());

    private final KundeDao kunden = new KundeDao();
    private final BuchungService buchungService = new BuchungService();
    private final ReservierungService reservierungService = new ReservierungService();

    /** Verteilt nach dem versteckten Feld „aktion“ auf Login, Registrierung, Speichern, Logout und Storno. */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        switch (Eingabe.text(req, "aktion", 20)) {
            case "login" -> login(req, resp);
            case "registrieren" -> registrieren(req, resp);
            case "speichern" -> speichern(req, resp);
            case "storno-buchung" -> buchungStornieren(req, resp);
            case "storno-reservierung" -> reservierungStornieren(req, resp);
            case "loeschen" -> kontoLoeschen(req, resp);
            case "logout" -> {
                req.getSession().removeAttribute("kunde");
                Weiterleitung.hinweis(req, "Du bist jetzt abgemeldet.");
                Weiterleitung.zu(req, resp, "index.jsp");
            }
            default -> Weiterleitung.zu(req, resp, "konto.jsp");
        }
    }

    /** Kunden-Login mit Sperre nach 5 Fehlversuchen. */
    private void login(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String email = Eingabe.text(req, "email", 120);
        String schluessel = "kunde:" + email;
        // Brute-Force-Schutz: nach 5 Fehlversuchen 15 Minuten gesperrt (siehe LoginSchutz)
        long gesperrt = LoginSchutz.STANDARD.gesperrtMinuten(schluessel);
        if (gesperrt > 0) {
            req.setAttribute("loginFehler", "Zu viele Fehlversuche. Bitte versuche es in " + gesperrt
                    + " Minuten noch einmal oder setze dein Passwort zurück.");
            req.getRequestDispatcher("/konto.jsp").forward(req, resp);
            return;
        }
        Kunde k = kunden.login(email, req.getParameter("passwort"));
        if (k == null) {
            LoginSchutz.STANDARD.fehlversuch(schluessel);
            LOG.info("Kunden-Login fehlgeschlagen: " + email);
            req.setAttribute("loginFehler", "E-Mail oder Passwort stimmt nicht.");
            req.getRequestDispatcher("/konto.jsp").forward(req, resp);
            return;
        }
        LoginSchutz.STANDARD.erfolg(schluessel);
        anmelden(req, k);
        Weiterleitung.hinweis(req, "Willkommen zurück, " + k.getVorname() + "!");
        Weiterleitung.zu(req, resp, Weiterleitung.zurueck(req, "konto.jsp"));
    }

    /** Neues Konto anlegen: Kontaktdaten prüfen, Passwort mindestens 8 Zeichen und zweimal gleich, E-Mail noch frei. */
    private void registrieren(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Kunde k = new Kunde();
        Map<String, String> fehler = Eingabe.neueFehlerliste();
        Eingabe.kontaktdatenLesen(req, k, fehler);
        String passwort = req.getParameter("passwort");
        if (passwort == null || passwort.length() < 8) {
            fehler.put("passwort", "Das Passwort braucht mindestens 8 Zeichen.");
        } else if (!passwort.equals(req.getParameter("passwort2"))) {
            fehler.put("passwort2", "Die beiden Passwörter sind nicht gleich.");
        }
        if (fehler.isEmpty() && !kunden.registrieren(k, passwort)) {
            fehler.put("email", "Mit dieser E-Mail-Adresse gibt es schon ein Konto. Bitte melde dich an.");
        }
        if (!fehler.isEmpty()) {
            req.setAttribute("fehler", fehler);
            req.getRequestDispatcher("/konto.jsp?neu=1").forward(req, resp);
            return;
        }
        anmelden(req, k);
        Weiterleitung.hinweis(req, "Dein Konto ist angelegt. Willkommen bei Bohnenglück, " + k.getVorname() + "!");
        Weiterleitung.zu(req, resp, Weiterleitung.zurueck(req, "konto.jsp"));
    }

    /** Geänderte Kontaktdaten speichern (die E-Mail-Adresse bleibt, sie ist der Login). */
    private void speichern(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Kunde k = (Kunde) req.getSession().getAttribute("kunde");
        if (k == null) {
            Weiterleitung.zu(req, resp, "konto.jsp");
            return;
        }
        // In eine Kopie lesen, damit bei Fehlern das Konto in der Session unverändert bleibt
        Kunde neu = new Kunde();
        neu.setId(k.getId());
        Map<String, String> fehler = Eingabe.neueFehlerliste();
        Eingabe.kontaktdatenLesen(req, neu, fehler);
        neu.setEmail(k.getEmail());     // die E-Mail-Adresse ist der Login und bleibt gleich
        fehler.remove("email");
        if (!fehler.isEmpty()) {
            req.setAttribute("fehler", fehler);
            req.getRequestDispatcher("/konto.jsp?bearbeiten=1").forward(req, resp);
            return;
        }
        kunden.aktualisieren(neu);
        req.getSession().setAttribute("kunde", neu);
        Weiterleitung.hinweis(req, "Deine Daten wurden gespeichert.");
        Weiterleitung.zu(req, resp, "konto.jsp");
    }

    /** Workshop-Buchung stornieren. Die Regeln (nur eigene, Frist 48 h) stehen im BuchungService. */
    private void buchungStornieren(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Kunde k = (Kunde) req.getSession().getAttribute("kunde");
        if (k != null) {
            try {
                Buchung b = buchungService.stornierenDurchKunde(Eingabe.zahl(req, "id", 0), k.getId());
                Weiterleitung.hinweis(req, "Deine Buchung " + b.getBuchungsnummer() + " ist storniert. Du bekommst eine Bestätigung per E-Mail.");
            } catch (GeschaeftsFehler e) {
                Weiterleitung.hinweis(req, e.getMessage());
            }
        }
        Weiterleitung.zu(req, resp, "konto.jsp");
    }

    /** Tischreservierung stornieren (nur eigene, nur bevor sie beginnt – siehe ReservierungService). */
    private void reservierungStornieren(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Kunde k = (Kunde) req.getSession().getAttribute("kunde");
        if (k != null) {
            try {
                Reservierung r = reservierungService.stornierenDurchKunde(Eingabe.zahl(req, "id", 0), k.getId());
                Weiterleitung.hinweis(req, "Deine Reservierung " + r.getNummer() + " ist storniert.");
            } catch (GeschaeftsFehler e) {
                Weiterleitung.hinweis(req, e.getMessage());
            }
        }
        Weiterleitung.zu(req, resp, "konto.jsp");
    }

    /**
     * Konto löschen. Zur Sicherheit muss man das Passwort noch einmal eingeben und ein Häkchen setzen –
     * so löscht niemand sein Konto aus Versehen oder an einem fremden, offen gelassenen Rechner.
     */
    private void kontoLoeschen(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Kunde k = (Kunde) req.getSession().getAttribute("kunde");
        if (k == null) {
            Weiterleitung.zu(req, resp, "konto.jsp");
            return;
        }
        if (req.getParameter("bestaetigt") == null || kunden.login(k.getEmail(), req.getParameter("passwort")) == null) {
            Weiterleitung.hinweis(req, "Das Konto wurde nicht gelöscht: Bitte setze das Häkchen und gib dein Passwort richtig ein.");
            Weiterleitung.zu(req, resp, "konto.jsp#loeschen");
            return;
        }
        kunden.loeschen(k.getId());
        req.getSession().invalidate();   // ganze Session weg: Login, Warenkorb, alles
        Weiterleitung.hinweis(req, "Dein Konto und deine Wunschliste sind gelöscht. Schade, dass du gehst!");   // neue Session
        Weiterleitung.zu(req, resp, "index.jsp");
    }

    /** Kunde in der Session merken. changeSessionId() vergibt eine neue Session-ID (Schutz vor "Session Fixation"). */
    private void anmelden(HttpServletRequest req, Kunde k) {
        req.changeSessionId();
        req.getSession().setAttribute("kunde", k);
    }
}
