package de.bohnenglueck.quiz;

import de.bohnenglueck.model.Produkt;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Das Kaffee-Quiz „Welcher Kaffee passt zu mir?“
 *
 * Ablauf: 5 Fragen, eine pro Seite (quiz.jsp). Die Antworten merkt sich der Server in der Session.
 * Am Ende vergleicht berechnen() die Antworten mit jeder Bohnensorte aus der Datenbank
 * und vergibt Punkte. Die drei Sorten mit den meisten Punkten sind die Empfehlung.
 *
 * Punkte (zusammen höchstens 100 = 100 % Übereinstimmung):
 *   Aroma        30   Lieblingsaroma ist das Hauptaroma der Sorte (18, wenn es ein Nebenaroma ist)
 *   Röstgrad     25   je näher am gewünschten Röstgrad, desto mehr
 *   Zubereitung  20   die Sorte eignet sich für die Zubereitungsart
 *   Milch        15   kräftige Röstungen passen besser zu viel Milch
 *   Koffein      10   abends gewinnt die koffeinfreie Sorte
 */
public class KaffeeQuiz {

    /** Eine Antwortmöglichkeit: wert = was gespeichert wird, titel und text = was man sieht. */
    public record Antwort(String wert, String titel, String text) {
        // Records haben Methoden wie wert() statt getWert(). Die EL in Tomcat 10 kennt nur get...,
        // darum ergänzen wir die Getter. In der JSP: ${a.wert}, ${a.titel}, ${a.text}
        public String getWert() { return wert; }
        public String getTitel() { return titel; }
        public String getText() { return text; }
    }

    /** Eine Frage mit Schlüssel (für die Session), Fragetext und Antworten. */
    public record Frage(String schluessel, String text, String hinweis, List<Antwort> antworten) {
        public String getSchluessel() { return schluessel; }
        public String getText() { return text; }
        public String getHinweis() { return hinweis; }
        public List<Antwort> getAntworten() { return antworten; }
    }

    /** Ein Ergebnis: Sorte, Übereinstimmung in Prozent und Gründe, warum sie passt. */
    public record Treffer(Produkt produkt, int prozent, List<String> gruende) implements java.io.Serializable {
        public Produkt getProdukt() { return produkt; }
        public int getProzent() { return prozent; }
        public List<String> getGruende() { return gruende; }
    }

    /** Alle 5 Fragen in der Reihenfolge des Quiz. */
    public static final List<Frage> FRAGEN = List.of(
        new Frage("zubereitung", "Wie bereitest du deinen Kaffee meistens zu?", "Davon hängt ab, welche Röstung ihr Aroma am besten entfaltet.", List.of(
            new Antwort("espresso", "Siebträger", "Espresso, Cappuccino & Co."),
            new Antwort("vollautomat", "Vollautomat", "Auf Knopfdruck"),
            new Antwort("filter", "Handfilter", "Oder Filtermaschine"),
            new Antwort("frenchpress", "French Press", "Vollmundig und einfach"))),
        new Frage("milch", "Wie trinkst du ihn am liebsten?", "Milch mildert Säure. Kräftige Röstungen setzen sich besser durch.", List.of(
            new Antwort("schwarz", "Schwarz", "Pur, ohne alles"),
            new Antwort("schuss", "Mit einem Schuss Milch", "Ein bisschen weicher"),
            new Antwort("viel", "Mit viel Milch", "Cappuccino, Latte, Flat White"))),
        new Frage("aroma", "Welche Aromen magst du am liebsten?", "Stell dir vor, du beißt in etwas Leckeres.", List.of(
            new Antwort("fruchtig", "Fruchtig & blumig", "Beeren, Zitrus, Jasmin"),
            new Antwort("schokoladig", "Schokoladig & karamellig", "Kakao, Karamell, Toffee"),
            new Antwort("nussig", "Nussig & mild", "Haselnuss, Mandel, Milchschokolade"),
            new Antwort("wuerzig", "Würzig & erdig", "Gewürze, dunkle Schokolade"))),
        new Frage("staerke", "Wie kräftig soll dein Kaffee sein?", "Helle Röstungen sind lebendig, dunkle schwer und intensiv.", List.of(
            new Antwort("2", "Fein & lebendig", "Leicht, mit feiner Säure"),
            new Antwort("3", "Ausgewogen", "Rund und harmonisch"),
            new Antwort("4", "Kräftig", "Vollmundig, wenig Säure"),
            new Antwort("5", "Richtig stark", "Intensiv und schwer"))),
        new Frage("tageszeit", "Wann trinkst du deinen Kaffee am liebsten?", "Nur eine Frage noch!", List.of(
            new Antwort("morgens", "Morgens", "Zum Wachwerden"),
            new Antwort("nachmittags", "Nachmittags", "Zu Kuchen und Gesprächen"),
            new Antwort("abends", "Abends", "Lieber ohne Koffein")))
    );

    /** Für die JSP: ${quiz.fragen} */
    public List<Frage> getFragen() { return FRAGEN; }

    /** Für die JSP: ${quiz.anzahl} */
    public int getAnzahl() { return FRAGEN.size(); }

    /** Prüft, ob es zu einer Frage diese Antwort gibt (Schutz vor manipulierten Formularen). */
    public static boolean gueltig(int frageNr, String wert) {
        if (frageNr < 1 || frageNr > FRAGEN.size() || wert == null) return false;
        return FRAGEN.get(frageNr - 1).antworten().stream().anyMatch(a -> a.wert().equals(wert));
    }

    /**
     * Berechnet die Top 3.
     * @param antworten Schlüssel der Frage → gewählter Wert, z. B. "milch" → "viel"
     * @param bohnen    alle Bohnensorten aus der Datenbank
     */
    public static List<Treffer> berechnen(Map<String, String> antworten, List<Produkt> bohnen) {
        String zubereitung = antworten.get("zubereitung");
        String milch = antworten.get("milch");
        String aroma = antworten.get("aroma");
        int wunschRoestgrad = Integer.parseInt(antworten.get("staerke"));
        boolean abends = "abends".equals(antworten.get("tageszeit"));

        List<Treffer> treffer = new ArrayList<>();
        for (Produkt p : bohnen) {
            int punkte = 0;
            List<String> gruende = new ArrayList<>();
            // "nussig,schokoladig" → Liste ["nussig", "schokoladig"]; das erste ist das Hauptaroma
            List<String> aromen = Arrays.asList(p.getAroma().split(","));
            int r = p.getRoestgrad();

            // 1. Aroma (max. 30)
            if (!aromen.isEmpty() && aromen.get(0).equals(aroma)) {
                punkte += 30;
                gruende.add("Schmeckt " + aromaText(aroma) + ", genau wie du es magst");
            } else if (aromen.contains(aroma)) {
                punkte += 18;
                gruende.add("Hat auch " + aromaText(aroma) + "e Noten");
            }

            // 2. Röstgrad (max. 25): pro Stufe Abstand 9 Punkte weniger, aber nie unter 0
            int abstand = Math.abs(r - wunschRoestgrad);
            punkte += Math.max(0, 25 - 9 * abstand);
            if (abstand == 0) gruende.add("Röstgrad " + r + " von 5, so kräftig wie gewünscht");

            // 3. Zubereitung (max. 20)
            if (Arrays.asList(p.getZubereitung().split(",")).contains(zubereitung)) {
                punkte += 20;
                gruende.add("Ideal für " + zubereitungText(zubereitung));
            }

            // 4. Milch (max. 15)
            int milchPunkte = switch (milch) {
                case "viel" -> r >= 4 ? 15 : r == 3 ? 9 : 3;
                case "schuss" -> r == 3 || r == 4 ? 15 : 9;
                default -> r <= 3 ? 15 : r == 4 ? 10 : 6;     // schwarz
            };
            punkte += milchPunkte;
            if (milchPunkte == 15 && "viel".equals(milch)) gruende.add("Setzt sich auch mit viel Milch durch");
            if (milchPunkte == 15 && "schwarz".equals(milch) && r <= 2) gruende.add("Pur getrunken am besten");

            // 5. Koffein (max. 10)
            if (abends) {
                if (p.isKoffeinfrei()) {
                    punkte += 10;
                    gruende.add(0, "Koffeinfrei, du kannst abends trotzdem gut schlafen");
                }
            } else {
                punkte += p.isKoffeinfrei() ? 4 : 10;
            }

            treffer.add(new Treffer(p, Math.min(100, punkte), gruende));
        }

        // Nach Punkten absteigend sortieren (bei Gleichstand gewinnt die besser bewertete Sorte)
        // und die besten drei nehmen
        treffer.sort(Comparator.comparingInt(Treffer::prozent)
                .thenComparingDouble(t -> t.produkt().getSterne()).reversed());
        return treffer.subList(0, Math.min(3, treffer.size()));
    }

    /** Wandelt den Schlüssel eines Aromas in Text für die Begründung um (z. B. „wuerzig“ → „würzig“). */
    private static String aromaText(String aroma) {
        return switch (aroma) {
            case "fruchtig" -> "fruchtig";
            case "schokoladig" -> "schokoladig";
            case "nussig" -> "nussig";
            default -> "würzig";
        };
    }

    /** Wandelt den Schlüssel einer Zubereitung in Text um (z. B. „frenchpress“ → „die French Press“). */
    private static String zubereitungText(String zubereitung) {
        return switch (zubereitung) {
            case "espresso" -> "deinen Siebträger";
            case "vollautomat" -> "deinen Vollautomaten";
            case "filter" -> "den Handfilter";
            default -> "die French Press";
        };
    }
}
