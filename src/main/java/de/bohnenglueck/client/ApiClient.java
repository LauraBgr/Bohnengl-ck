package de.bohnenglueck.client;

import jakarta.json.Json;
import jakarta.json.JsonArray;
import jakarta.json.JsonObject;
import jakarta.json.JsonReader;
import jakarta.json.JsonValue;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLConnection;
import java.time.LocalDate;

/**
 * Ein REST-/JSON-Client mit Java-„Bordmitteln“ (Vorlesung Kap. 9, Folie 8):
 * URLConnection öffnet die Verbindung, JsonReader liest die JSON-Antwort.
 *
 * Läuft als eigenständiges Programm – NICHT in Tomcat. Damit sieht man, dass der REST-Service
 * von jedem beliebigen Client genutzt werden kann (Kap. 5, Folie 11: „beliebige Nicht-Java-View-Techniken“).
 *
 * Starten (Tomcat muss laufen): in IntelliJ den Startknopf „REST-Client“
 *   (Run-Konfiguration .run/REST-Client.run.xml, startet die main-Methode dieser Klasse)
 */
public class ApiClient {

    private static final String BASIS = "http://localhost:8080/bohnenglueck/api";

    /** Startpunkt des Programms: ruft nacheinander vier REST-Adressen auf und gibt die Antworten lesbar aus. */
    public static void main(String[] args) throws IOException {
        // 1. Alle Bohnen
        System.out.println("=== GET /api/produkte?kategorie=bohnen ===");
        JsonArray produkte = laden("/produkte?kategorie=bohnen").asJsonArray();
        for (JsonValue v : produkte) {
            JsonObject p = v.asJsonObject();
            System.out.printf("%3d  %-28s %6.2f €   Röstgrad %d   %.1f ★%n",
                    p.getInt("id"), p.getString("name"), p.getJsonNumber("preis").doubleValue(),
                    p.getInt("roestgrad"), p.getJsonNumber("sterne").doubleValue());
        }

        // 2. Ein einzelnes Produkt
        System.out.println("\n=== GET /api/produkte/7 ===");
        JsonObject eins = laden("/produkte/7").asJsonObject();
        System.out.println("Name: " + eins.getString("name"));
        System.out.println("Bild: " + eins.getString("bild"));

        // 3. Workshop-Termine
        System.out.println("\n=== GET /api/termine ===");
        for (JsonValue v : laden("/termine").asJsonArray()) {
            JsonObject t = v.asJsonObject();
            System.out.printf("%s  %-28s %s   %d von %d frei%n", t.getString("datum"), t.getString("workshop"),
                    t.getString("uhrzeit"), t.getInt("frei"), t.getInt("plaetze"));
        }

        // 4. Freie Tischzeiten übermorgen für 4 Personen
        String tag = LocalDate.now().plusDays(2).toString();
        System.out.println("\n=== GET /api/reservierung/frei/" + tag + "/4 ===");
        System.out.println("Freie Zeiten: " + laden("/reservierung/frei/" + tag + "/4").asJsonObject().getJsonArray("zeiten"));

        // 5. Fehlerfall: 12 Personen → HTTP 400 mit JSON-Fehlermeldung
        System.out.println("\n=== GET /api/reservierung/frei/" + tag + "/12 ===");
        System.out.println(laden("/reservierung/frei/" + tag + "/12"));
    }

    /** Ruft eine Adresse auf und liest die Antwort als JSON (auch bei Fehlerstatus wie 400 oder 404). */
    private static JsonValue laden(String pfad) throws IOException {
        URLConnection con = URI.create(BASIS + pfad).toURL().openConnection();
        con.setRequestProperty("Accept", "application/json");
        HttpURLConnection http = (HttpURLConnection) con;
        int status = http.getResponseCode();
        try (InputStream in = status < 400 ? http.getInputStream() : http.getErrorStream();
             JsonReader reader = Json.createReader(in)) {
            if (status >= 400) System.out.println("HTTP-Status " + status);
            return reader.readValue();
        }
    }
}
