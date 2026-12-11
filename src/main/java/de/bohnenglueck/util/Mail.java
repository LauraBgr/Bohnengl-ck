package de.bohnenglueck.util;

import de.bohnenglueck.model.Bestellung;
import de.bohnenglueck.model.Buchung;
import de.bohnenglueck.model.Position;
import de.bohnenglueck.model.Reservierung;
import de.bohnenglueck.model.Steuer;
import jakarta.activation.DataHandler;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Part;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import jakarta.mail.util.ByteArrayDataSource;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Year;
import java.util.Locale;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Verschickt Bestätigungs-E-Mails über einen SMTP-Server (z. B. Gmail).
 *
 * Die Zugangsdaten stehen bewusst NICHT in der WAR-Datei, sondern im Tomcat-Ordner:
 *   apache-tomcat-10.1.61/conf/bohnenglueck-mail.properties
 * So landen sie nie in einer weitergegebenen WAR und bleiben beim Neu-Deployen erhalten.
 * Fehlt die Datei oder steht dort aktiv=false, werden keine Mails verschickt – die Website
 * funktioniert trotzdem ganz normal.
 *
 * Jede Mail besteht aus einer HTML-Fassung im Design der Website und einer reinen Textfassung
 * für Mailprogramme ohne HTML. Das Kopfbild (resources/mail/kopf.jpg) wird mitgeschickt
 * (Content-ID "kopf"), damit es auch ohne Internetverbindung zum Café-Server angezeigt wird.
 * E-Mail-Programme verstehen nur einfaches HTML: deshalb Tabellen statt Flexbox und alle
 * Styles direkt am Element (style="…") statt in einer CSS-Datei.
 *
 * Versendet wird in einem eigenen Hintergrund-Thread: Der Kunde muss nicht warten, bis der
 * Mailserver antwortet, und ein Versandfehler macht die Buchung nicht kaputt.
 */
public final class Mail {

    private static final Logger LOG = Logger.getLogger(Mail.class.getName());
    private static final Properties EINSTELLUNGEN = laden();
    private static final byte[] KOPFBILD = kopfbild();
    private static final ExecutorService VERSAND = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "bohnenglueck-mail");
        t.setDaemon(true);
        return t;
    });

    // Farben und Schriften wie in css/style.css (:root)
    private static final String HINTERGRUND = "#0b0a09", FLAECHE = "#151311", KARTE = "#1c1916", LINIE = "#2e2924";
    private static final String TEXT = "#f3ece2", GRAU = "#a39a8f", GOLD = "#c9a26b";
    private static final String TITEL = "'Playfair Display',Georgia,'Times New Roman',serif";
    private static final String SCHRIFT = "Inter,-apple-system,'Helvetica Neue',Arial,sans-serif";
    private static final String ADRESSE = "Röstergasse 12, 10115 Berlin";

    /** Privater Konstruktor: Diese Klasse hat nur statische Methoden, Objekte davon braucht man nicht. */
    private Mail() { }

    /** Sendet die Bestätigung für eine Workshop-Buchung an die angegebene E-Mail-Adresse. */
    public static void buchungBestaetigen(Buchung b) {
        String workshop = b.getTermin().getWorkshop().getName();
        String termin = b.getTermin().getDatumLang() + ", " + b.getTermin().getUhrzeit() + " Uhr";

        StringBuilder zeilen = new StringBuilder()
                .append(zeile("Workshop", e(workshop)))
                .append(zeile("Termin", e(termin)))
                .append(zeile("Ort", "Café Bohnenglück<br>" + ADRESSE))
                .append(zeile("Personen", b.getPersonen() + " × " + euro(b.getEinzelpreis())));
        if (b.getRabattProzent() > 0) {
            zeilen.append(zeile("Gruppenrabatt", b.getRabattProzent() + " % (−" + euro(b.getRabatt()) + ")"));
        }
        zeilen.append(zeile("Bezahlt per", e(b.getZahlungsart())));
        if (b.getAnmerkungen() != null && !b.getAnmerkungen().isBlank()) {
            zeilen.append(zeile("Deine Anmerkung", e(b.getAnmerkungen())));
        }
        zeilen.append(summe("Gesamtpreis", euro(b.getGesamtpreis())));
        zeilen.append(zeile("Darin enthalten", "19 % MwSt. " + euro(b.getMwst())));   // Workshops: Regelsatz

        String html = rahmen("Workshop-Buchung",
                "Danke, " + e(b.getVorname()) + "!",
                "Dein Platz ist reserviert.",
                nummer("Buchungsnummer", b.getBuchungsnummer())
                        + tabelle(zeilen.toString())
                        + hinweis("Bitte sei etwa <strong style=\"color:" + TEXT + ";\">10 Minuten vor Beginn</strong> da. "
                                + "Wir freuen uns auf dich!")
                        + knopf("Zu den Workshops", "workshops.jsp"));

        StringBuilder text = new StringBuilder()
                .append("Hallo ").append(b.getVorname()).append(",\n\n")
                .append("danke für deine Buchung! Dein Platz ist reserviert.\n\n")
                .append("Buchungsnummer: ").append(b.getBuchungsnummer()).append('\n')
                .append("Workshop:       ").append(workshop).append('\n')
                .append("Termin:         ").append(termin).append('\n')
                .append("Ort:            Café Bohnenglück, ").append(ADRESSE).append('\n')
                .append("Personen:       ").append(b.getPersonen()).append('\n');
        if (b.getRabattProzent() > 0) {
            text.append("Gruppenrabatt:  ").append(b.getRabattProzent()).append(" % (−").append(euro(b.getRabatt())).append(")\n");
        }
        text.append("Gesamtpreis:    ").append(euro(b.getGesamtpreis())).append(" (inkl. 19 % MwSt. ").append(euro(b.getMwst())).append(")\n")
            .append("Bezahlt per:    ").append(b.getZahlungsart()).append("\n\n")
            .append("Bitte sei etwa 10 Minuten vor Beginn da.\n\n")
            .append("Bis bald!\nDein Team vom Café Bohnenglück\n");
        senden(b.getEmail(), "Deine Workshop-Buchung " + b.getBuchungsnummer(), text.toString(), html);
    }

    /** Sendet die Bestätigung für eine Shop-Bestellung. */
    public static void bestellungBestaetigen(Bestellung b) {
        StringBuilder zeilen = new StringBuilder();
        for (Position p : b.getPositionen()) {
            zeilen.append(zeile(p.getMenge() + " ×", e(p.getName()), euro(p.getSumme())));
        }
        if (b.getGutscheinCode() != null) {
            zeilen.append(zeile("", "Gutschein " + e(b.getGutscheinCode()), "−" + euro(b.getGutscheinRabatt())));
        }
        zeilen.append(zeile("", "Versand", b.getVersand() == 0 ? "kostenlos" : euro(b.getVersand())))
              .append(summe("Gesamtpreis", euro(b.getGesamtpreis())));
        // Enthaltene Mehrwertsteuer je Steuersatz (Wertgutscheine mit 0 % haben keine Zeile)
        for (Steuer.Zeile st : b.getSteuern()) {
            if (st.getSteuer() > 0) zeilen.append(zeile("", "enthaltene MwSt. " + st.getSatzText() + " %", euro(st.getSteuer())));
        }

        String html = rahmen("Shop-Bestellung",
                "Danke, " + e(b.getVorname()) + "!",
                "Deine Bestellung ist eingegangen.",
                nummer("Bestellnummer", b.getBestellnummer())
                        + tabelle(zeilen.toString())
                        + tabelle(zeile("Lieferung an", e(b.getName()) + "<br>" + e(b.getAdresse()))
                                + zeile("Bezahlt per", e(b.getZahlungsart())))
                        + hinweis("Wir rösten <strong style=\"color:" + TEXT + ";\">frisch</strong> und verschicken innerhalb von 2 Werktagen.")
                        + knopf("Weiter einkaufen", "shop.jsp"));

        StringBuilder text = new StringBuilder()
                .append("Hallo ").append(b.getVorname()).append(",\n\n")
                .append("danke für deine Bestellung!\n\n")
                .append("Bestellnummer: ").append(b.getBestellnummer()).append("\n\n");
        for (Position p : b.getPositionen()) {
            text.append(p.getMenge()).append(" × ").append(p.getName()).append("  ").append(euro(p.getSumme())).append('\n');
        }
        if (b.getGutscheinCode() != null) {
            text.append("\nGutschein:     ").append(b.getGutscheinCode()).append(" −").append(euro(b.getGutscheinRabatt()));
        }
        text.append("\nVersand:       ").append(b.getVersand() == 0 ? "kostenlos" : euro(b.getVersand())).append('\n')
            .append("Gesamtpreis:   ").append(euro(b.getGesamtpreis())).append('\n');
        for (Steuer.Zeile st : b.getSteuern()) {
            if (st.getSteuer() > 0) text.append("  enthaltene MwSt. ").append(st.getSatzText()).append(" %: ").append(euro(st.getSteuer())).append('\n');
        }
        text.append("Bezahlt per:   ").append(b.getZahlungsart()).append("\n\n")
            .append("Lieferung an:\n").append(b.getName()).append('\n').append(b.getAdresse()).append("\n\n")
            .append("Wir rösten frisch und verschicken innerhalb von 2 Werktagen.\n\n")
            .append("Dein Team vom Café Bohnenglück\n");
        senden(b.getEmail(), "Deine Bestellung " + b.getBestellnummer(), text.toString(), html);
    }

    /** Benachrichtigt den Kunden, dass seine Bestellung verschickt wurde (Status „versendet“ im Admin-Bereich). */
    public static void versandMelden(Bestellung b) {
        StringBuilder zeilen = new StringBuilder();
        for (Position p : b.getPositionen()) {
            zeilen.append(zeile(p.getMenge() + " ×", e(p.getName()), ""));
        }
        String html = rahmen("Versand",
                "Gute Nachricht, " + e(b.getVorname()) + "!",
                "Dein Paket ist unterwegs.",
                nummer("Bestellnummer", b.getBestellnummer())
                        + tabelle(zeilen.toString())
                        + tabelle(zeile("Lieferung an", e(b.getName()) + "<br>" + e(b.getAdresse())))
                        + hinweis("Die Lieferung dauert in der Regel <strong style=\"color:" + TEXT + ";\">1–2 Werktage</strong>. Viel Freude mit deinem Kaffee!")
                        + knopf("Zu meinem Konto", "konto.jsp"));
        StringBuilder text = new StringBuilder()
                .append("Hallo ").append(b.getVorname()).append(",\n\n")
                .append("deine Bestellung ").append(b.getBestellnummer()).append(" ist unterwegs:\n\n");
        for (Position p : b.getPositionen()) text.append(p.getMenge()).append(" × ").append(p.getName()).append('\n');
        text.append("\nLieferung an:\n").append(b.getName()).append('\n').append(b.getAdresse()).append("\n\n")
            .append("Die Lieferung dauert in der Regel 1–2 Werktage.\n\nDein Team vom Café Bohnenglück\n");
        senden(b.getEmail(), "Deine Bestellung " + b.getBestellnummer() + " ist unterwegs", text.toString(), html);
    }

    /** Bestätigt die Stornierung einer Workshop-Buchung. */
    public static void stornoBestaetigen(Buchung b) {
        String workshop = b.getTermin().getWorkshop().getName();
        String termin = b.getTermin().getDatumLang() + ", " + b.getTermin().getUhrzeit() + " Uhr";
        String html = rahmen("Stornierung",
                "Schade, " + e(b.getVorname()) + ".",
                "Deine Buchung ist storniert.",
                nummer("Buchungsnummer", b.getBuchungsnummer())
                        + tabelle(zeile("Workshop", e(workshop)) + zeile("Termin", e(termin))
                                + zeile("Personen", String.valueOf(b.getPersonen()))
                                + summe("Erstattung", euro(b.getGesamtpreis())))
                        + hinweis("Der Betrag wird auf dein Zahlungsmittel (" + e(b.getZahlungsart()) + ") zurückgebucht. "
                                + "<em>Demo: Es wurde nichts abgebucht, also wird auch nichts erstattet.</em>")
                        + knopf("Neuen Termin finden", "workshops.jsp"));
        String text = "Hallo " + b.getVorname() + ",\n\n"
                + "deine Buchung " + b.getBuchungsnummer() + " ist storniert.\n\n"
                + "Workshop: " + workshop + "\nTermin:   " + termin + "\nPersonen: " + b.getPersonen() + "\n"
                + "Erstattung: " + euro(b.getGesamtpreis()) + " auf " + b.getZahlungsart() + "\n\n"
                + "Dein Team vom Café Bohnenglück\n";
        senden(b.getEmail(), "Stornierung " + b.getBuchungsnummer(), text, html);
    }

    /** Schickt den Link zum Zurücksetzen des Passworts. link ist die vollständige Adresse mit Token. */
    public static void passwortLink(String an, String vorname, String link, int minuten) {
        String html = rahmen("Passwort vergessen",
                "Hallo " + e(vorname) + ",",
                "hier ist dein Link.",
                "<p style=\"margin:0 0 24px;font-size:15px;line-height:1.6;color:" + TEXT + ";\">"
                        + "Klicke auf den Button, um ein neues Passwort festzulegen. Der Link ist " + minuten
                        + " Minuten gültig und funktioniert nur einmal.</p>"
                        + knopfAdresse("Neues Passwort festlegen", link)
                        + hinweis("Du hast das nicht angefordert? Dann ignoriere diese Mail einfach – dein Passwort bleibt, wie es ist."));
        String text = "Hallo " + vorname + ",\n\n"
                + "über diesen Link legst du ein neues Passwort fest (" + minuten + " Minuten gültig, nur einmal nutzbar):\n\n"
                + link + "\n\n"
                + "Du hast das nicht angefordert? Dann ignoriere diese Mail einfach.\n\n"
                + "Dein Team vom Café Bohnenglück\n";
        senden(an, "Neues Passwort für dein Bohnenglück-Konto", text, html);
    }

    /** Double-Opt-in: Link zum Bestätigen der Newsletter-Anmeldung (und zum Abmelden). */
    public static void newsletterBestaetigen(String an, String bestaetigen, String abmelden) {
        String html = rahmen("Newsletter",
                "Fast geschafft!",
                "Bitte bestätige deine Anmeldung.",
                "<p style=\"margin:0 0 24px;font-size:15px;line-height:1.6;color:" + TEXT + ";\">"
                        + "Einmal im Monat: neue Bohnen, Workshop-Termine und Rabatte. Bestätige mit einem Klick, "
                        + "dass du den Newsletter bekommen möchtest.</p>"
                        + knopfAdresse("Anmeldung bestätigen", bestaetigen)
                        + hinweis("Du hast dich nicht angemeldet? Dann ignoriere diese Mail – ohne Klick bekommst du nichts. "
                                + "Abmelden geht jederzeit: <a href=\"" + e(abmelden) + "\" style=\"color:" + GOLD + ";\">hier abmelden</a>."));
        String text = "Hallo,\n\nbitte bestätige deine Anmeldung zum Newsletter von Café Bohnenglück:\n\n" + bestaetigen
                + "\n\nDu hast dich nicht angemeldet? Dann ignoriere diese Mail.\nAbmelden: " + abmelden
                + "\n\nDein Team vom Café Bohnenglück\n";
        senden(an, "Bitte bestätige deinen Newsletter", text, html);
    }

    /** Bestätigt eine Tischreservierung. */
    public static void reservierungBestaetigen(Reservierung r) {
        String wann = r.getDatumLang() + ", " + r.getUhrzeitText() + " Uhr";
        StringBuilder zeilen = new StringBuilder()
                .append(zeile("Wann", e(wann)))
                .append(zeile("Personen", String.valueOf(r.getPersonen())))
                .append(zeile("Tisch", e(r.getTischName())))
                .append(zeile("Ort", "Café Bohnenglück<br>" + ADRESSE));
        if (r.getAnmerkungen() != null && !r.getAnmerkungen().isBlank()) zeilen.append(zeile("Deine Anmerkung", e(r.getAnmerkungen())));
        String html = rahmen("Tischreservierung",
                "Danke, " + e(r.getVorname()) + "!",
                "Dein Tisch ist reserviert.",
                nummer("Reservierungsnummer", r.getNummer())
                        + tabelle(zeilen.toString())
                        + hinweis("Wir halten den Tisch <strong style=\"color:" + TEXT + ";\">15 Minuten</strong> für dich frei. "
                                + "Planänderung? Sag uns kurz Bescheid oder storniere im Kundenkonto.")
                        + knopf("Zur Website", "index.jsp"));
        String text = "Hallo " + r.getVorname() + ",\n\n"
                + "dein Tisch ist reserviert.\n\n"
                + "Reservierungsnummer: " + r.getNummer() + "\n"
                + "Wann:     " + wann + "\nPersonen: " + r.getPersonen() + "\nTisch:    " + r.getTischName() + "\n\n"
                + "Wir halten den Tisch 15 Minuten für dich frei.\n\nDein Team vom Café Bohnenglück\n";
        senden(r.getEmail(), "Deine Reservierung " + r.getNummer(), text, html);
    }

    /** Stoppt den Hintergrund-Thread (beim Beenden der Webanwendung, siehe AppListener). */
    public static void beenden() {
        VERSAND.shutdownNow();
    }

    // ---------------------------------------------------------------------------------------
    // HTML-Bausteine
    // ---------------------------------------------------------------------------------------

    /** Seitengerüst: Logo, Kopfbild, Überschrift, Inhalt, Fuß mit Adresse und Öffnungszeiten. */
    private static String rahmen(String ueberzeile, String titel, String titelGold, String inhalt) {
        String bild = KOPFBILD == null ? "" :
                "<tr><td style=\"padding:0 0 28px;\"><img src=\"cid:kopf\" width=\"560\" alt=\"Café Bohnenglück\" "
                + "style=\"display:block;width:100%;max-width:560px;height:auto;border:0;border-radius:18px;\"></td></tr>";
        return "<!doctype html><html lang=\"de\"><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
                + "<meta name=\"color-scheme\" content=\"dark\"><meta name=\"supported-color-schemes\" content=\"dark\">"
                // Keine Schriften von Google laden: Das würde beim Öffnen der Mail die IP-Adresse an Google senden.
                // Die meisten Mail-Programme ignorieren Web-Schriften ohnehin; es greifen die Ersatzschriften (Georgia, Arial).
                + "<title>" + titel + "</title></head>"
                + "<body style=\"margin:0;padding:0;background:" + HINTERGRUND + ";\">"
                + "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"background:" + HINTERGRUND + ";\">"
                + "<tr><td align=\"center\" style=\"padding:32px 16px;\">"
                + "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"max-width:560px;font-family:" + SCHRIFT + ";color:" + TEXT + ";\">"
                // Logo
                + "<tr><td style=\"padding:0 0 24px;\">"
                + "<span style=\"font-family:" + TITEL + ";font-size:24px;font-weight:600;color:" + GOLD + ";\">Bohnenglück</span>"
                + "<span style=\"float:right;font-size:11px;letter-spacing:3px;text-transform:uppercase;color:" + GRAU + ";line-height:32px;\">Café · Rösterei</span>"
                + "</td></tr>"
                + bild
                // Überschrift
                + "<tr><td style=\"padding:0 0 28px;\">"
                + "<div style=\"font-size:12px;font-weight:600;letter-spacing:4px;text-transform:uppercase;color:" + GOLD + ";\">" + ueberzeile + "</div>"
                + "<h1 style=\"margin:10px 0 0;font-family:" + TITEL + ";font-size:36px;line-height:1.15;font-weight:600;color:" + TEXT + ";\">"
                + titel + "<br><em style=\"font-weight:500;color:" + GOLD + ";\">" + titelGold + "</em></h1>"
                + "</td></tr>"
                + "<tr><td>" + inhalt + "</td></tr>"
                // Fuß
                + "<tr><td style=\"padding:36px 0 0;border-top:1px solid " + LINIE + ";font-size:13px;line-height:1.7;color:" + GRAU + ";\">"
                + "<span style=\"font-family:" + TITEL + ";font-size:16px;color:" + GOLD + ";\">Café Bohnenglück</span><br>"
                + ADRESSE + "<br>Mo–Fr 7–19 Uhr · Sa–So 9–18 Uhr<br><br>"
                + "<span style=\"font-size:11px;\">© " + Year.now() + " Café Bohnenglück. Du bekommst diese Mail, weil du bei uns gebucht oder bestellt hast.</span>"
                + "</td></tr>"
                + "</table></td></tr></table></body></html>";
    }

    /** Hervorgehobene Karte mit Buchungs- oder Bestellnummer. */
    private static String nummer(String label, String nummer) {
        return "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"background:" + KARTE
                + ";border:1px solid " + LINIE + ";border-radius:18px;margin:0 0 16px;\"><tr><td style=\"padding:22px 26px;\">"
                + "<div style=\"font-size:11px;font-weight:600;letter-spacing:3px;text-transform:uppercase;color:" + GRAU + ";\">" + label + "</div>"
                + "<div style=\"font-family:" + TITEL + ";font-size:28px;font-weight:600;color:" + GOLD + ";letter-spacing:1px;margin-top:4px;\">" + e(nummer) + "</div>"
                + "</td></tr></table>";
    }

    /** Karte mit Detailzeilen (siehe zeile und summe). */
    private static String tabelle(String zeilen) {
        return "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"background:" + FLAECHE
                + ";border:1px solid " + LINIE + ";border-radius:18px;margin:0 0 16px;\"><tr><td style=\"padding:8px 26px;\">"
                + "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\">" + zeilen + "</table>"
                + "</td></tr></table>";
    }

    /** Eine Tabellenzeile „Beschriftung | Wert“ für die HTML-Mail. */
    private static String zeile(String label, String wert) {
        return "<tr><td valign=\"top\" style=\"padding:12px 16px 12px 0;border-bottom:1px solid " + LINIE + ";font-size:13px;color:" + GRAU + ";width:38%;\">" + label + "</td>"
                + "<td valign=\"top\" style=\"padding:12px 0;border-bottom:1px solid " + LINIE + ";font-size:15px;line-height:1.5;color:" + TEXT + ";\">" + wert + "</td></tr>";
    }

    /** Zeile mit drei Spalten, z. B. für Warenkorb-Positionen: Menge · Name · Preis. */
    private static String zeile(String links, String mitte, String rechts) {
        return "<tr><td valign=\"top\" style=\"padding:12px 12px 12px 0;border-bottom:1px solid " + LINIE + ";font-size:13px;color:" + GRAU + ";white-space:nowrap;width:40px;\">" + links + "</td>"
                + "<td valign=\"top\" style=\"padding:12px 0;border-bottom:1px solid " + LINIE + ";font-size:15px;color:" + TEXT + ";\">" + mitte + "</td>"
                + "<td valign=\"top\" align=\"right\" style=\"padding:12px 0 12px 12px;border-bottom:1px solid " + LINIE + ";font-size:15px;color:" + TEXT + ";white-space:nowrap;\">" + rechts + "</td></tr>";
    }

    /** Letzte Zeile einer Tabelle: Gesamtpreis groß und golden. */
    private static String summe(String label, String wert) {
        return "<tr><td colspan=\"3\" style=\"padding:16px 0 12px;\"><table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\"><tr>"
                + "<td style=\"font-size:13px;font-weight:600;letter-spacing:2px;text-transform:uppercase;color:" + GRAU + ";\">" + label + "</td>"
                + "<td align=\"right\" style=\"font-family:" + TITEL + ";font-size:26px;font-weight:600;color:" + GOLD + ";white-space:nowrap;\">" + wert + "</td>"
                + "</tr></table></td></tr>";
    }

    /** Ein hervorgehobener Hinweis mit goldenem Strich links. */
    private static String hinweis(String html) {
        return "<p style=\"margin:8px 0 24px;padding:0 0 0 16px;border-left:3px solid " + GOLD + ";font-size:15px;line-height:1.6;color:" + GRAU + ";\">" + html + "</p>";
    }

    /** Goldener Button – nur, wenn in den Einstellungen die Adresse der Website steht (seite=…). */
    private static String knopf(String text, String pfad) {
        String seite = EINSTELLUNGEN.getProperty("seite", "").trim();
        if (seite.isEmpty()) {
            return "";
        }
        String url = (seite.endsWith("/") ? seite : seite + "/") + pfad;
        return "<table role=\"presentation\" cellpadding=\"0\" cellspacing=\"0\" style=\"margin:0 0 36px;\"><tr>"
                + "<td style=\"background:" + GOLD + ";border-radius:999px;\">"
                + "<a href=\"" + e(url) + "\" style=\"display:inline-block;padding:14px 30px;font-size:15px;font-weight:600;color:" + HINTERGRUND + ";text-decoration:none;\">" + text + " →</a>"
                + "</td></tr></table>";
    }

    /** Adresse der Website aus den Einstellungen (seite=…), oder null, wenn keine eingetragen ist. */
    public static String seitenAdresse() {
        String seite = EINSTELLUNGEN.getProperty("seite", "").trim();
        if (seite.isEmpty()) return null;
        return seite.endsWith("/") ? seite : seite + "/";
    }

    /** Goldener Button mit fester Adresse (z. B. für den Passwort-Link, der immer da sein muss). */
    private static String knopfAdresse(String text, String url) {
        return "<table role=\"presentation\" cellpadding=\"0\" cellspacing=\"0\" style=\"margin:0 0 36px;\"><tr>"
                + "<td style=\"background:" + GOLD + ";border-radius:999px;\">"
                + "<a href=\"" + e(url) + "\" style=\"display:inline-block;padding:14px 30px;font-size:15px;font-weight:600;color:" + HINTERGRUND + ";text-decoration:none;\">" + text + " →</a>"
                + "</td></tr></table>";
    }

    /** Maskiert Sonderzeichen (Schutz vor HTML-Injection – Namen und Anmerkungen tippen Besucher ein). */
    private static String e(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }

    // ---------------------------------------------------------------------------------------
    // Versand
    // ---------------------------------------------------------------------------------------

    /**
     * Verschickt eine Mail mit HTML- und Textfassung im Hintergrund-Thread.
     * Nur wenn in der Konfiguration aktiv=true steht und die Adresse in „erlaubt“ vorkommt (falls gesetzt).
     */
    private static void senden(String an, String betreff, String text, String html) {
        if (!"true".equalsIgnoreCase(EINSTELLUNGEN.getProperty("aktiv"))) {
            return;
        }
        if (!erlaubt(an)) {
            LOG.info("Keine E-Mail an " + an + ": Adresse steht nicht in 'erlaubt'");
            return;
        }
        // submit(): Der Versand läuft im Hintergrund-Thread. Der Besucher sieht seine Bestätigungsseite sofort,
        // auch wenn der Mailserver ein paar Sekunden braucht. Ein Fehler beim Versand macht die Buchung nicht kaputt.
        VERSAND.submit(() -> {
            try {
                // 1. Verbindungsdaten zum Mailserver (SMTP) aus der Konfiguration
                Properties smtp = new Properties();
                smtp.put("mail.smtp.host", EINSTELLUNGEN.getProperty("smtp.host"));
                smtp.put("mail.smtp.port", EINSTELLUNGEN.getProperty("smtp.port", "587"));
                smtp.put("mail.smtp.auth", "true");
                // Verbindung verschlüsseln (nur für lokale Test-Mailserver wie MailHog abschaltbar: smtp.starttls=false)
                String tls = EINSTELLUNGEN.getProperty("smtp.starttls", "true");
                smtp.put("mail.smtp.starttls.enable", tls);
                smtp.put("mail.smtp.starttls.required", tls);
                smtp.put("mail.smtp.connectiontimeout", "10000");
                smtp.put("mail.smtp.timeout", "10000");
                String benutzer = EINSTELLUNGEN.getProperty("benutzer");
                String passwort = EINSTELLUNGEN.getProperty("passwort");
                Session session = Session.getInstance(smtp, new Authenticator() {
                    /** Liefert dem Mailserver Benutzername und App-Passwort aus der Konfiguration. */
                    @Override
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(benutzer, passwort);
                    }
                });

                // 2. Die Mail zusammenbauen: Absender, Empfänger, Betreff, Inhalt (Text- und HTML-Fassung)
                MimeMessage mail = new MimeMessage(session);
                mail.setFrom(new InternetAddress(benutzer, EINSTELLUNGEN.getProperty("absendername", "Café Bohnenglück"), "UTF-8"));
                mail.setRecipients(Message.RecipientType.TO, InternetAddress.parse(an, true));
                mail.setSubject(betreff, "UTF-8");
                mail.setContent(inhalt(text, html));
                // 3. Abschicken
                Transport.send(mail);
                LOG.info("Bestätigung verschickt: " + betreff);
            } catch (MessagingException | IOException e) {
                LOG.log(Level.WARNING, "E-Mail konnte nicht verschickt werden: " + betreff, e);
            }
        });
    }

    /**
     * Aufbau der Mail:  related ( alternative ( Text | HTML ) + Kopfbild )
     * "alternative" = das Mailprogramm zeigt die beste Fassung, die es kann;
     * "related" = das Bild gehört zur HTML-Fassung und erscheint nicht als Anhang.
     */
    static MimeMultipart inhalt(String text, String html) throws MessagingException {
        MimeBodyPart textTeil = new MimeBodyPart();
        textTeil.setText(text, "UTF-8");
        MimeBodyPart htmlTeil = new MimeBodyPart();
        htmlTeil.setText(html, "UTF-8", "html");
        MimeMultipart alternativ = new MimeMultipart("alternative");
        alternativ.addBodyPart(textTeil);
        alternativ.addBodyPart(htmlTeil);

        MimeBodyPart alternativTeil = new MimeBodyPart();
        alternativTeil.setContent(alternativ);
        MimeMultipart gesamt = new MimeMultipart("related");
        gesamt.addBodyPart(alternativTeil);
        if (KOPFBILD != null) {
            MimeBodyPart bild = new MimeBodyPart();
            bild.setDataHandler(new DataHandler(new ByteArrayDataSource(KOPFBILD, "image/jpeg")));
            bild.setContentID("<kopf>");
            bild.setDisposition(Part.INLINE);
            bild.setFileName("bohnenglueck.jpg");
            gesamt.addBodyPart(bild);
        }
        return gesamt;
    }

    /**
     * Schutz beim Testen: Steht in den Einstellungen eine Liste "erlaubt" (kommagetrennt),
     * geht nur an diese Adressen eine Mail. Ein Eintrag mit @ vorne (z. B. @gmail.com) erlaubt
     * eine ganze Domain. Ist die Liste leer oder fehlt sie, sind alle Adressen erlaubt.
     */
    private static boolean erlaubt(String an) {
        String liste = EINSTELLUNGEN.getProperty("erlaubt", "").trim();
        if (liste.isEmpty()) {
            return true;
        }
        String adresse = an.trim().toLowerCase(Locale.ROOT);
        for (String eintrag : liste.split(",")) {
            String e = eintrag.trim().toLowerCase(Locale.ROOT);
            if (!e.isEmpty() && (e.startsWith("@") ? adresse.endsWith(e) : adresse.equals(e))) {
                return true;
            }
        }
        return false;
    }

    /** Liest conf/bohnenglueck-mail.properties aus dem Tomcat-Ordner – AUSSERHALB der WAR, damit das Passwort nie mitausgeliefert wird. */
    private static Properties laden() {
        Properties p = new Properties();
        Path datei = Path.of(System.getProperty("catalina.base", "."), "conf", "bohnenglueck-mail.properties");
        if (!Files.exists(datei)) {
            LOG.info("Kein E-Mail-Versand: " + datei + " fehlt");
            return p;
        }
        try (Reader in = Files.newBufferedReader(datei, StandardCharsets.UTF_8)) {   // UTF-8, damit "Café" stimmt
            p.load(in);
        } catch (IOException e) {
            LOG.log(Level.WARNING, "E-Mail-Einstellungen konnten nicht gelesen werden", e);
        }
        return p;
    }

    /** Lädt das Kopfbild der Mails einmal aus den Ressourcen (wird jeder Mail angehängt). */
    private static byte[] kopfbild() {
        try (InputStream in = Mail.class.getResourceAsStream("/mail/kopf.jpg")) {
            return in == null ? null : in.readAllBytes();
        } catch (IOException e) {
            return null;
        }
    }

    /** Formatiert einen Betrag deutsch, z. B. 12.9 → „12,90 €“. */
    private static String euro(double betrag) {
        return String.format(Locale.GERMANY, "%.2f €", betrag);
    }
}
