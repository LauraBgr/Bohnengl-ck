package de.bohnenglueck.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Year;
import java.time.ZoneId;
import java.util.List;

/**
 * Feste Inhalte der Website: Speisekarte, Team und Öffnungszeiten.
 * Jedes Produkt hat ein "Motiv": Das ist der Name seines Fotos im Ordner bilder/ (z. B. "croissant" → bilder/croissant.jpg).
 *
 * Shop-Produkte, Workshops, Termine, Buchungen, Kunden und Bewertungen liegen dagegen in der
 * MySQL-Datenbank (siehe Paket de.bohnenglueck.db), weil sie sich ständig ändern.
 * Die Speisekarte bleibt hier im Code, weil sie sich selten ändert.
 *
 * Die JSP-Seiten holen sich ein Objekt dieser Klasse mit <jsp:useBean id="sortiment" ...> und lesen
 * die Listen per EL, z. B. ${sortiment.speisekarte} ruft getSpeisekarte() auf.
 */
public class Sortiment {

    private static final ZoneId BERLIN = ZoneId.of("Europe/Berlin");

    // ---------- Speisekarte ----------

    /** Die Speisekarte des Cafés (fest im Code, ändert sich selten). In der JSP: ${sortiment.speisekarte} */
    public List<Kategorie> getSpeisekarte() {
        return List.of(
            new Kategorie("kaffee", "Kaffee", List.of(
                new Produkt("kaffee", "Espresso", "Hausröstung „Glücksbohne“.", 2.40, "espresso"),
                new Produkt("kaffee", "Cappuccino", "Espresso mit cremigem Milchschaum.", 3.60, "cappuccino"),
                new Produkt("kaffee", "Flat White", "Doppelter Espresso, feiner Schaum.", 3.90, "flatwhite"),
                new Produkt("kaffee", "Iced Latte", "Auf Eis, mit Milch nach Wahl.", 4.20, "icedlatte"))),
            new Kategorie("fruehstueck", "Frühstück", List.of(
                new Produkt("fruehstueck", "Buttercroissant", "Mit Butter und Marmelade.", 3.20, "croissant"),
                new Produkt("fruehstueck", "Avocado-Toast", "Sauerteig, pochiertes Ei, Chili.", 8.90, "avocado"),
                new Produkt("fruehstueck", "Granola-Bowl", "Joghurt, Erdbeeren, Honig und Granola.", 7.50, "granola"),
                new Produkt("fruehstueck", "Bohnenglück-Frühstück", "Brötchen, Käse, Ei und ein Kaffee.", 12.90, "fruehstueck"))),
            new Kategorie("kuchen", "Kuchen & Süßes", List.of(
                new Produkt("kuchen", "Käsekuchen", "Cremig, nach Omas Rezept.", 4.20, "kaesekuchen"),
                new Produkt("kuchen", "Blaubeer-Muffin", "Saftig, mit frischen Blaubeeren.", 3.80, "muffin"),
                new Produkt("kuchen", "Brownie", "Vegan und glutenfrei.", 3.50, "brownie"),
                new Produkt("kuchen", "Cookie", "Mit Zartbitter-Schokolade.", 2.50, "cookie")))
        );
    }

    // ---------- Team ----------

    /** Das Team für die Seite „Über uns“. In der JSP: ${sortiment.team} */
    public List<Person> getTeam() {
        return List.of(
            new Person("Lena", "Gründerin und Röstmeisterin. Hat 2018 alles in ihrer Garage gestartet.", "team-lena"),
            new Person("Jonas", "Head Barista. Zeichnet die schönsten Latte-Art-Schwäne der Stadt.", "team-jonas"),
            new Person("Mira", "Konditorin. Verantwortlich für jeden einzelnen Kuchen.", "team-mira")
        );
    }

    // ---------- Öffnungszeiten (dynamisch!) ----------

    /**
     * Prüft anhand der aktuellen Uhrzeit in Berlin, ob das Café gerade geöffnet hat.
     * Mo–Fr 7–19 Uhr, Sa–So 9–18 Uhr. In der JSP: ${sortiment.geoeffnet}
     */
    public boolean isGeoeffnet() {
        LocalDate heute = LocalDate.now(BERLIN);
        LocalTime jetzt = LocalTime.now(BERLIN);
        boolean wochenende = heute.getDayOfWeek() == DayOfWeek.SATURDAY || heute.getDayOfWeek() == DayOfWeek.SUNDAY;
        LocalTime auf = wochenende ? LocalTime.of(9, 0) : LocalTime.of(7, 0);
        LocalTime zu = wochenende ? LocalTime.of(18, 0) : LocalTime.of(19, 0);
        return !jetzt.isBefore(auf) && jetzt.isBefore(zu);
    }

    /** Aktuelles Jahr für den Copyright-Hinweis im Footer. */
    public int getJahr() {
        return Year.now(BERLIN).getValue();
    }
}
