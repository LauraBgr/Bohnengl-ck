package de.bohnenglueck.util;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * Schutz vor „Brute-Force“: Wer zu oft ein falsches Passwort eingibt, wird für eine Weile gesperrt.
 * So kann niemand automatisch tausende Passwörter durchprobieren.
 *
 * Gezählt wird pro Schlüssel, z. B. "kunde:demo@bohnenglueck.de" oder "admin:admin".
 * Die Zähler liegen im Arbeitsspeicher (ConcurrentHashMap, sicher bei gleichzeitigen Anfragen).
 * Nach einem Neustart von Tomcat sind sie weg – für diese Anwendung reicht das.
 *
 * Die Uhr (Clock) wird übergeben, damit der JUnit-Test die Zeit vorspulen kann.
 */
public class LoginSchutz {

    private static final Logger LOG = Logger.getLogger(LoginSchutz.class.getName());

    public static final int MAX_FEHLVERSUCHE = 5;
    public static final Duration SPERRZEIT = Duration.ofMinutes(15);

    /** Eine gemeinsame Instanz für die ganze Anwendung (Kunden- und Admin-Login). */
    public static final LoginSchutz STANDARD = new LoginSchutz(Clock.systemUTC());

    private final Clock uhr;
    private final Map<String, Zaehler> zaehler = new ConcurrentHashMap<>();

    private static final class Zaehler {
        int fehlversuche;
        Instant gesperrtBis;
    }

    /** @param uhr die Uhr, nach der die Sperrzeit läuft (in der Anwendung die Systemuhr, im Test eine verstellbare) */
    public LoginSchutz(Clock uhr) {
        this.uhr = uhr;
    }

    /** Wie viele Minuten ist der Schlüssel noch gesperrt? 0 = nicht gesperrt. */
    public long gesperrtMinuten(String schluessel) {
        Zaehler z = zaehler.get(normal(schluessel));
        if (z == null || z.gesperrtBis == null) return 0;
        Duration rest = Duration.between(uhr.instant(), z.gesperrtBis);
        if (rest.isNegative() || rest.isZero()) {
            zaehler.remove(normal(schluessel));   // Sperre abgelaufen → wieder von vorn zählen
            return 0;
        }
        return Math.max(1, (rest.toSeconds() + 59) / 60);   // aufrunden, damit nie "0 Minuten" dasteht
    }

    /** Falsches Passwort: Zähler erhöhen und ab MAX_FEHLVERSUCHE sperren. */
    public void fehlversuch(String schluessel) {
        Zaehler z = zaehler.computeIfAbsent(normal(schluessel), k -> new Zaehler());
        // synchronized: Kommen zwei falsche Passwörter gleichzeitig an, zählen beide (kein „verlorenes“ ++)
        synchronized (z) {
            z.fehlversuche++;
            if (z.fehlversuche >= MAX_FEHLVERSUCHE) {
                z.gesperrtBis = uhr.instant().plus(SPERRZEIT);
                LOG.warning("Login gesperrt nach " + z.fehlversuche + " Fehlversuchen: " + schluessel);
            }
        }
    }

    /** Richtiges Passwort: Zähler löschen. */
    public void erfolg(String schluessel) {
        zaehler.remove(normal(schluessel));
    }

    /** Groß-/Kleinschreibung und Leerzeichen angleichen, damit „Demo@…“ und „demo@…“ derselbe Zähler sind. */
    private static String normal(String schluessel) {
        return schluessel.trim().toLowerCase();
    }
}
