package de.bohnenglueck.web;

import de.bohnenglueck.db.NewsletterDao;
import de.bohnenglueck.util.Eingabe;
import de.bohnenglueck.util.LoginSchutz;
import de.bohnenglueck.util.Mail;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Newsletter mit Double-Opt-in (in Deutschland Pflicht, damit niemand fremde Adressen anmelden kann):
 *   POST /newsletter              E-Mail eintragen (Formular im Footer) → Mail mit Bestätigungslink
 *   GET  /newsletter?bestaetigen=… Link aus der Mail → angemeldet
 *   GET  /newsletter?abmelden=…    Link aus der Mail → Eintrag gelöscht
 * Gespeichert wird über JPA (NewsletterDao, Entity NewsletterAbo).
 */
@WebServlet("/newsletter")
public class NewsletterServlet extends HttpServlet {

    private final NewsletterDao newsletter = new NewsletterDao();

    /** Anmeldung aus dem Formular im Footer. Die Antwort ist immer gleich (verrät nicht, wer schon angemeldet ist). */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String email = Eingabe.text(req, "email", 120);
        if (!Eingabe.istEmail(email)) {
            Weiterleitung.hinweis(req, "Bitte gib eine gültige E-Mail-Adresse an.");
        } else {
            String schluessel = "newsletter:" + email;
            // Bremse: höchstens 5 Bestätigungsmails pro Adresse, dann 15 Minuten Pause (gegen Mail-Fluten)
            if (LoginSchutz.STANDARD.gesperrtMinuten(schluessel) == 0) {
                LoginSchutz.STANDARD.fehlversuch(schluessel);
                String token = newsletter.anmelden(email);
                if (token != null) {   // null = schon bestätigt, dann keine neue Mail
                    String t = URLEncoder.encode(token, StandardCharsets.UTF_8);
                    String basis = Weiterleitung.basisAdresse(req) + "newsletter?";
                    Mail.newsletterBestaetigen(email, basis + "bestaetigen=" + t, basis + "abmelden=" + t);
                }
            }
            Weiterleitung.hinweis(req, "Fast geschafft: Bitte bestätige die Anmeldung über den Link in der E-Mail an " + email + ".");
        }
        Weiterleitung.zu(req, resp, Weiterleitung.zurueck(req, "index.jsp"));
    }

    /** Links aus der Mail. Ein GET, damit ein Klick in der Mail genügt. */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String bestaetigen = req.getParameter("bestaetigen");
        String abmelden = req.getParameter("abmelden");
        if (bestaetigen != null) {
            String email = newsletter.bestaetigen(bestaetigen);
            Weiterleitung.hinweis(req, email == null ? "Dieser Link ist nicht (mehr) gültig."
                    : "Danke! Der Newsletter geht ab jetzt an " + email + ".");
        } else if (abmelden != null) {
            Weiterleitung.hinweis(req, newsletter.abmelden(abmelden) ? "Du bist vom Newsletter abgemeldet."
                    : "Diese Adresse war nicht (mehr) angemeldet.");
        }
        Weiterleitung.zu(req, resp, "index.jsp");
    }
}
