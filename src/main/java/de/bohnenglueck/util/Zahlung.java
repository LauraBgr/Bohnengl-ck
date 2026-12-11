package de.bohnenglueck.util;

import jakarta.servlet.http.HttpServletRequest;
import java.time.YearMonth;
import java.util.Map;

/**
 * SIMULIERTE Zahlung für Workshops und Shop – es fließt kein echtes Geld!
 *
 * Geprüft wird nur, ob die Eingaben plausibel sind:
 *  - Kreditkarte: Name, Kartennummer (mit Luhn-Prüfziffer, wie bei echten Karten), Ablaufdatum, CVC
 *  - PayPal: eine gültige E-Mail-Adresse
 *
 * Gespeichert wird später nur die Zahlungsart und z. B. "Visa •••• 4242".
 * Die vollständige Kartennummer und den CVC speichert man NIE (das wäre in echt auch verboten).
 *
 * Testkarte zum Ausprobieren: 4242 4242 4242 4242, ein Datum in der Zukunft, CVC 123
 */
public final class Zahlung {

    /** Privater Konstruktor: Diese Klasse hat nur statische Methoden, Objekte davon braucht man nicht. */
    private Zahlung() { }

    /** Ergebnis einer erfolgreichen Prüfung: Zahlungsart und gekürzte Info. */
    public record Ergebnis(String zahlungsart, String zahlungsinfo) { }

    /**
     * Prüft die Zahlungsdaten aus dem Formular.
     * @return das Ergebnis, oder null, wenn etwas falsch ist (dann stehen die Fehler in der Map)
     */
    public static Ergebnis pruefen(HttpServletRequest req, Map<String, String> fehler) {
        String art = Eingabe.text(req, "zahlungsart", 20);

        if (art.equals("paypal")) {
            String email = Eingabe.text(req, "paypal_email", 120);
            if (!Eingabe.istEmail(email)) {
                fehler.put("paypal_email", "Bitte gib die E-Mail-Adresse deines PayPal-Kontos an.");
                return null;
            }
            return new Ergebnis("PayPal", email);
        }

        if (art.equals("karte")) {
            String inhaber = Eingabe.text(req, "karte_name", 60);
            // replaceAll entfernt Leerzeichen und Bindestriche, z. B. "4242 4242 ..." → "4242424242..."
            String nummer = Eingabe.text(req, "karte_nummer", 30).replaceAll("[\\s-]", "");
            String ablauf = Eingabe.text(req, "karte_ablauf", 7);
            String cvc = Eingabe.text(req, "karte_cvc", 4);

            if (inhaber.isEmpty()) fehler.put("karte_name", "Bitte gib den Namen auf der Karte an.");
            if (!nummer.matches("\\d{13,19}") || !luhnGueltig(nummer)) fehler.put("karte_nummer", "Diese Kartennummer ist ungültig.");
            if (!ablaufGueltig(ablauf)) fehler.put("karte_ablauf", "Bitte gib ein gültiges Ablaufdatum an (MM/JJ).");
            if (!cvc.matches("\\d{3,4}")) fehler.put("karte_cvc", "Der CVC hat 3 oder 4 Ziffern.");
            if (!fehler.isEmpty()) return null;

            return new Ergebnis("Kreditkarte", kartenmarke(nummer) + " •••• " + nummer.substring(nummer.length() - 4));
        }

        fehler.put("zahlungsart", "Bitte wähle eine Zahlungsart.");
        return null;
    }

    /**
     * Luhn-Algorithmus: So erkennen echte Kartensysteme Tippfehler.
     * Von rechts nach links wird jede zweite Ziffer verdoppelt (ist das Ergebnis > 9, zieht man 9 ab).
     * Ist die Summe aller Ziffern durch 10 teilbar, ist die Nummer gültig.
     */
    static boolean luhnGueltig(String nummer) {
        int summe = 0;
        boolean verdoppeln = false;
        for (int i = nummer.length() - 1; i >= 0; i--) {
            int ziffer = nummer.charAt(i) - '0';
            if (verdoppeln) {
                ziffer *= 2;
                if (ziffer > 9) ziffer -= 9;
            }
            summe += ziffer;
            verdoppeln = !verdoppeln;
        }
        return summe % 10 == 0;
    }

    /** Ablaufdatum im Format MM/JJ, und es darf nicht in der Vergangenheit liegen. */
    static boolean ablaufGueltig(String ablauf) {
        if (!ablauf.matches("(0[1-9]|1[0-2])/\\d{2}")) return false;
        int monat = Integer.parseInt(ablauf.substring(0, 2));
        int jahr = 2000 + Integer.parseInt(ablauf.substring(3));
        return !YearMonth.of(jahr, monat).isBefore(YearMonth.now());
    }

    /** Die erste Ziffer verrät die Kartenmarke. */
    static String kartenmarke(String nummer) {
        return switch (nummer.charAt(0)) {
            case '4' -> "Visa";
            case '5', '2' -> "Mastercard";
            case '3' -> "American Express";
            default -> "Karte";
        };
    }
}
