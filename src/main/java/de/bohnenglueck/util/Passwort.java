package de.bohnenglueck.util;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Passwörter sicher speichern und prüfen.
 *
 * Passwörter werden NIE im Klartext gespeichert. Stattdessen speichern wir einen "Hash":
 * eine Art Fingerabdruck, aus dem man das Passwort nicht zurückrechnen kann.
 *
 * Verfahren: PBKDF2 mit SHA-256 (ist in Java schon eingebaut, keine Extra-Bibliothek nötig).
 *  - Salt: eine zufällige Zeichenfolge pro Passwort. Dadurch haben zwei gleiche Passwörter
 *    trotzdem verschiedene Hashes, und vorberechnete Tabellen ("Rainbow Tables") nützen nichts.
 *  - Iterationen: Der Hash wird 210.000-mal berechnet. Für einen Login merkt man das kaum,
 *    aber wer Millionen Passwörter durchprobieren will, braucht dafür sehr lange.
 *
 * Gespeichert wird alles in einem Text:  iterationen:salt:hash  (Salt und Hash in Base64)
 */
public final class Passwort {

    private static final String VERFAHREN = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONEN = 210_000;
    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256;
    private static final SecureRandom ZUFALL = new SecureRandom();

    /** Privater Konstruktor: Diese Klasse hat nur statische Methoden, Objekte davon braucht man nicht. */
    private Passwort() { }

    /** Erzeugt den Text, der in der Datenbank gespeichert wird. */
    public static String hashen(String passwort) {
        byte[] salt = new byte[SALT_BYTES];
        ZUFALL.nextBytes(salt);
        byte[] hash = berechnen(passwort, salt, ITERATIONEN);
        Base64.Encoder b64 = Base64.getEncoder();
        return ITERATIONEN + ":" + b64.encodeToString(salt) + ":" + b64.encodeToString(hash);
    }

    /** Prüft, ob ein eingegebenes Passwort zum gespeicherten Hash passt. */
    public static boolean pruefen(String passwort, String gespeichert) {
        if (passwort == null || gespeichert == null) return false;
        String[] teile = gespeichert.split(":");
        if (teile.length != 3) return false;
        int iterationen = Integer.parseInt(teile[0]);
        byte[] salt = Base64.getDecoder().decode(teile[1]);
        byte[] erwartet = Base64.getDecoder().decode(teile[2]);
        byte[] berechnet = berechnen(passwort, salt, iterationen);
        // MessageDigest.isEqual vergleicht immer alle Bytes (gleich lange Laufzeit),
        // damit man aus der Antwortzeit nichts über den Hash ablesen kann
        return MessageDigest.isEqual(erwartet, berechnet);
    }

    /** Die eigentliche PBKDF2-Berechnung: Passwort + Salt, viele Tausend Mal gehasht (macht Durchprobieren langsam). */
    private static byte[] berechnen(String passwort, byte[] salt, int iterationen) {
        try {
            PBEKeySpec spec = new PBEKeySpec(passwort.toCharArray(), salt, iterationen, HASH_BITS);
            return SecretKeyFactory.getInstance(VERFAHREN).generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("PBKDF2 ist nicht verfügbar", e);
        }
    }

    /**
     * Kleines Hilfsprogramm, um einen Hash für das SQL-Skript zu erzeugen, z. B. für ein neues Admin-Passwort:
     *   java -cp WEB-INF/classes de.bohnenglueck.util.Passwort meinNeuesPasswort
     */
    public static void main(String[] args) {
        System.out.println(hashen(args.length > 0 ? args[0] : "bohnenglueck"));
    }
}
