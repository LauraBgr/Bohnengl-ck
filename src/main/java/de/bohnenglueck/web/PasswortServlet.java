package de.bohnenglueck.web;

import de.bohnenglueck.db.KundeDao;
import de.bohnenglueck.util.Eingabe;
import de.bohnenglueck.util.LoginSchutz;
import de.bohnenglueck.util.Mail;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * „Passwort vergessen“ in zwei Schritten:
 *   1. aktion=anfordern: E-Mail eingeben → Link mit Token per Mail (passwort-vergessen.jsp)
 *   2. aktion=setzen:    Link öffnen → neues Passwort festlegen (passwort-neu.jsp?token=…)
 *
 * Wichtig: In Schritt 1 sagen wir IMMER dasselbe, egal ob es die Adresse gibt. Sonst könnte jemand
 * ausprobieren, welche E-Mail-Adressen bei uns ein Konto haben.
 */
@WebServlet("/passwort")
public class PasswortServlet extends HttpServlet {

    private final KundeDao kunden = new KundeDao();

    /** Zwei Formulare, ein Servlet: aktion=setzen (neues Passwort) oder sonst Link anfordern. */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if ("setzen".equals(req.getParameter("aktion"))) {
            setzen(req, resp);
        } else {
            anfordern(req, resp);
        }
    }

    /** Schritt 1: Link per Mail schicken, falls es das Konto gibt. Antwort immer gleich. */
    private void anfordern(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String email = Eingabe.text(req, "email", 120);
        String schluessel = "reset:" + email;
        // Auch hier eine Bremse, damit niemand fremde Postfächer mit Mails flutet
        if (Eingabe.istEmail(email) && LoginSchutz.STANDARD.gesperrtMinuten(schluessel) == 0) {
            LoginSchutz.STANDARD.fehlversuch(schluessel);
            KundeDao.ResetAnfrage anfrage = kunden.resetAnfordern(email);
            if (anfrage != null) {
                Mail.passwortLink(anfrage.kunde().getEmail(), anfrage.kunde().getVorname(),
                        Weiterleitung.basisAdresse(req) + "passwort-neu.jsp?token=" + anfrage.token(), KundeDao.RESET_GUELTIG_MINUTEN);
            }
        }
        Weiterleitung.hinweis(req, "Wenn es ein Konto mit dieser Adresse gibt, ist jetzt eine E-Mail mit einem Link unterwegs. "
                + "Schau auch im Spam-Ordner nach.");
        Weiterleitung.zu(req, resp, "passwort-vergessen.jsp?gesendet=1");
    }

    /** Schritt 2: neues Passwort prüfen und mit dem Token aus dem Link speichern. */
    private void setzen(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String token = Eingabe.text(req, "token", 100);
        String passwort = req.getParameter("passwort");
        String fehler = null;
        if (passwort == null || passwort.length() < 8) {
            fehler = "Das Passwort braucht mindestens 8 Zeichen.";
        } else if (!passwort.equals(req.getParameter("passwort2"))) {
            fehler = "Die beiden Passwörter sind nicht gleich.";
        }
        if (fehler != null) {
            req.setAttribute("fehlerText", fehler);
            req.getRequestDispatcher("/passwort-neu.jsp").forward(req, resp);
            return;
        }
        if (!kunden.passwortZuruecksetzen(token, passwort)) {
            Weiterleitung.hinweis(req, "Der Link ist abgelaufen oder wurde schon benutzt. Bitte fordere einen neuen an.");
            Weiterleitung.zu(req, resp, "passwort-vergessen.jsp");
            return;
        }
        Weiterleitung.hinweis(req, "Dein neues Passwort ist gespeichert. Du kannst dich jetzt anmelden.");
        Weiterleitung.zu(req, resp, "konto.jsp");
    }
}
