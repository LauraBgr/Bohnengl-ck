package de.bohnenglueck.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Zufällige, nicht erratbare Zeichenketten für den CSRF-Schutz und „Passwort vergessen“.
 *
 * SecureRandom statt Random: Random ist vorhersagbar, SecureRandom nimmt echten Zufall vom Betriebssystem.
 */
public final class Token {

    private static final SecureRandom ZUFALL = new SecureRandom();

    /** Privater Konstruktor: Diese Klasse hat nur statische Methoden, Objekte davon braucht man nicht. */
    private Token() { }

    /** 32 Zufallsbytes als URL-taugliche Zeichenkette (43 Zeichen, nur A–Z, a–z, 0–9, - und _). */
    public static String neu() {
        byte[] bytes = new byte[32];
        ZUFALL.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** SHA-256 als Hex-Text. In der Datenbank steht nur dieser Hash, nie das Token selbst. */
    public static String sha256(String text) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);   // SHA-256 gibt es in jeder Java-Version
        }
    }

    /**
     * Vergleicht zwei Tokens in immer gleicher Zeit (MessageDigest.isEqual).
     * Ein normales equals() bricht beim ersten falschen Zeichen ab – an der Laufzeit
     * könnte ein Angreifer sonst Zeichen für Zeichen erraten („Timing-Angriff“).
     */
    public static boolean gleich(String a, String b) {
        if (a == null || b == null) return false;
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
