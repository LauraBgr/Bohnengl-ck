package de.bohnenglueck.util;

import de.bohnenglueck.model.Kontaktdaten;
import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Hilfsmethoden zum Prüfen von Formulareingaben auf dem SERVER.
 *
 * Warum auf dem Server, wenn es im HTML schon "required" gibt? Weil man die Prüfung im Browser
 * leicht umgehen kann (z. B. mit den Entwicklertools). Nur was der Server prüft, ist sicher.
 *
 * Fehler werden in einer Map gesammelt: Feldname → Fehlermeldung.
 * Die JSP zeigt sie dann neben dem jeweiligen Feld an: ${fehler.email}
 */
public final class Eingabe {

    // Reguläre Ausdrücke (Muster) für die Prüfungen
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern PLZ = Pattern.compile("^\\d{5}$");                 // genau 5 Ziffern
    private static final Pattern TELEFON = Pattern.compile("^[0-9 +()/-]{6,25}$");    // Ziffern, Leerzeichen, + ( ) / -

    /** Privater Konstruktor: Diese Klasse hat nur statische Methoden, Objekte davon braucht man nicht. */
    private Eingabe() { }

    /** Liest einen Parameter, entfernt Leerzeichen am Anfang/Ende und kürzt zu lange Eingaben. Nie null. */
    public static String text(HttpServletRequest req, String name, int maxLaenge) {
        String wert = req.getParameter(name);
        if (wert == null) return "";
        wert = wert.trim();
        return wert.length() > maxLaenge ? wert.substring(0, maxLaenge) : wert;
    }

    /** Liest eine ganze Zahl. Ist das Feld leer oder keine Zahl, kommt der Ersatzwert zurück. */
    public static int zahl(HttpServletRequest req, String name, int ersatz) {
        try {
            return Integer.parseInt(req.getParameter(name).trim());
        } catch (NumberFormatException | NullPointerException e) {
            return ersatz;
        }
    }

    /**
     * Liest einen Geldbetrag wie "12,90" oder "12.90". Leer oder ungültig → ersatz.
     * Gerundet auf Cent, damit keine Werte wie 12.899999 gespeichert werden.
     */
    public static double betrag(HttpServletRequest req, String name, double ersatz) {
        String wert = text(req, name, 20).replace(',', '.');
        if (!wert.matches("\\d{1,6}(\\.\\d{1,2})?")) return ersatz;
        return Math.round(Double.parseDouble(wert) * 100) / 100.0;
    }

    /** Grobe Prüfung einer E-Mail-Adresse: etwas@etwas.etwas, ohne Leerzeichen. */
    public static boolean istEmail(String s) { return EMAIL.matcher(s).matches(); }

    /** Telefonnummer: 6 bis 25 Zeichen aus Ziffern, Leerzeichen, + ( ) / - */
    public static boolean istTelefon(String s) { return TELEFON.matcher(s).matches(); }

    /** Neue, leere Fehler-Map. LinkedHashMap behält die Reihenfolge der Felder bei. */
    public static Map<String, String> neueFehlerliste() { return new LinkedHashMap<>(); }

    /**
     * Liest Vorname, Nachname, E-Mail, Telefon und Adresse aus dem Formular in das Objekt ziel
     * und trägt fehlende oder falsche Angaben in die Fehler-Map ein.
     * Wird von der Workshop-Buchung, der Shop-Kasse und der Registrierung gemeinsam benutzt.
     */
    public static void kontaktdatenLesen(HttpServletRequest req, Kontaktdaten ziel, Map<String, String> fehler) {
        ziel.setVorname(text(req, "vorname", 60));
        ziel.setNachname(text(req, "nachname", 60));
        ziel.setEmail(text(req, "email", 120));
        ziel.setTelefon(text(req, "telefon", 40));
        ziel.setStrasse(text(req, "strasse", 100));
        ziel.setHausnummer(text(req, "hausnummer", 10));
        ziel.setPlz(text(req, "plz", 10));
        ziel.setOrt(text(req, "ort", 60));

        if (ziel.getVorname().isEmpty()) fehler.put("vorname", "Bitte gib deinen Vornamen an.");
        if (ziel.getNachname().isEmpty()) fehler.put("nachname", "Bitte gib deinen Nachnamen an.");
        if (!istEmail(ziel.getEmail())) fehler.put("email", "Bitte gib eine gültige E-Mail-Adresse an.");
        if (!istTelefon(ziel.getTelefon())) fehler.put("telefon", "Bitte gib eine Telefonnummer an (nur Ziffern, Leerzeichen, + und -).");
        if (ziel.getStrasse().isEmpty()) fehler.put("strasse", "Bitte gib deine Straße an.");
        if (ziel.getHausnummer().isEmpty()) fehler.put("hausnummer", "Hausnummer fehlt.");
        if (!PLZ.matcher(ziel.getPlz()).matches()) fehler.put("plz", "Die PLZ hat 5 Ziffern.");
        if (ziel.getOrt().isEmpty()) fehler.put("ort", "Bitte gib deinen Ort an.");
    }
}
