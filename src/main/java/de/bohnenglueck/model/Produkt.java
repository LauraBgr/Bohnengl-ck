package de.bohnenglueck.model;

import java.io.Serializable;

/**
 * Ein Produkt: ein Gericht der Speisekarte oder ein Artikel im Shop.
 *
 * Das ist eine sogenannte JavaBean: private Felder plus öffentliche Getter.
 * In der JSP greift man mit der Expression Language (EL) darauf zu:
 * ${produkt.name} ruft automatisch getName() auf.
 */
public class Produkt implements Serializable {

    /** Versionsnummer für die Serialisierung (siehe Vorlesung Kap. 2: Objekte serialisierbar machen). */
    private static final long serialVersionUID = 1L;

    private final String kategorie;    // z. B. "bohnen", "abo", "kaffee" (für Filter und Anker)
    private final String name;
    private final String beschreibung;
    private final double preis;        // als Zahl, damit die JSP es als Währung formatieren kann
    private final String preisZusatz;  // z. B. "ab" oder "/ Monat" (darf leer sein)
    private final String motiv;        // Name des Fotos in bilder/, z. B. "tuete", "hoodie", "croissant"
    private final String herkunft;     // nur bei Bohnen, sonst null
    private final int roestgrad;       // 1 (hell) bis 5 (dunkel), 0 = keine Angabe
    private final String etikett;      // z. B. "Bestseller", sonst null
    private String bildText = "";      // optionale Beschriftung auf dem Etikett (z. B. Betrag auf dem Gutschein)

    // Diese Felder gibt es nur bei Shop-Produkten aus der Datenbank (Tabelle produkt)
    private int id;                    // Primärschlüssel aus MySQL
    private String aroma = "";         // für das Kaffee-Quiz, z. B. "nussig,schokoladig"
    private String zubereitung = "";   // für das Kaffee-Quiz, z. B. "espresso,vollautomat"
    private boolean koffeinfrei;
    private double sterne;             // Durchschnitt der Bewertungen, z. B. 4.5
    private int fuellmengeGramm;       // z. B. 250 bei Bohnen; 0 = Ware wird nicht nach Gewicht verkauft
    private int anzahlBewertungen;
    private boolean aktiv = true;      // false = im Admin-Bereich ausgeblendet, im Shop unsichtbar

    public Produkt(String kategorie, String name, String beschreibung, double preis, String preisZusatz,
                   String motiv, String herkunft, int roestgrad, String etikett) {
        this.kategorie = kategorie;
        this.name = name;
        this.beschreibung = beschreibung;
        this.preis = preis;
        this.preisZusatz = preisZusatz;
        this.motiv = motiv;
        this.herkunft = herkunft;
        this.roestgrad = roestgrad;
        this.etikett = etikett;
    }

    /** Kurzform für einfache Produkte ohne Herkunft, Röstgrad und Etikett. */
    public Produkt(String kategorie, String name, String beschreibung, double preis, String motiv) {
        this(kategorie, name, beschreibung, preis, "", motiv, null, 0, null);
    }

    public String getKategorie() { return kategorie; }
    /** Mehrwertsteuersatz (7, 19 oder 0), z. B. für „inkl. 7 % MwSt.“ auf der Produktseite. */
    public int getMwstSatz() { return (int) Steuer.satz(kategorie, motiv); }
    public String getName() { return name; }
    public String getBeschreibung() { return beschreibung; }
    public double getPreis() { return preis; }
    public String getPreisZusatz() { return preisZusatz; }

    /** true, wenn der Zusatz HINTER den Preis gehört (z. B. "11,90 € / Monat"), false bei "ab 12,90 €". */
    public boolean isZusatzHinten() { return preisZusatz != null && preisZusatz.startsWith("/"); }
    public String getHerkunft() { return herkunft; }
    public int getRoestgrad() { return roestgrad; }
    public String getEtikett() { return etikett; }

    /** Motiv = Dateiname des Produktfotos (bilder/<motiv>.jpg, siehe WEB-INF/tags/produktbild.tag). In der JSP: ${produkt.motiv} */
    public String getMotiv() { return motiv; }

    public String getBildText() { return bildText; }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getAroma() { return aroma; }
    public void setAroma(String aroma) { this.aroma = aroma == null ? "" : aroma; }
    public String getZubereitung() { return zubereitung; }
    public void setZubereitung(String zubereitung) { this.zubereitung = zubereitung == null ? "" : zubereitung; }
    public boolean isKoffeinfrei() { return koffeinfrei; }
    public void setKoffeinfrei(boolean koffeinfrei) { this.koffeinfrei = koffeinfrei; }
    public int getFuellmengeGramm() { return fuellmengeGramm; }
    public void setFuellmengeGramm(int fuellmengeGramm) { this.fuellmengeGramm = fuellmengeGramm; }
    /** Grundpreis pro Kilogramm (Preisangabenverordnung): 12,90 € für 250 g → 51,60 € / kg. 0 = keine Angabe. */
    public double getGrundpreis() {
        return fuellmengeGramm <= 0 ? 0 : Math.round(preis * 1000 / fuellmengeGramm * 100) / 100.0;
    }
    public double getSterne() { return sterne; }
    public void setSterne(double sterne) { this.sterne = sterne; }
    public int getAnzahlBewertungen() { return anzahlBewertungen; }
    public void setAnzahlBewertungen(int anzahlBewertungen) { this.anzahlBewertungen = anzahlBewertungen; }

    public boolean isAktiv() { return aktiv; }
    public void setAktiv(boolean aktiv) { this.aktiv = aktiv; }

    /** Sterne auf halbe Sterne gerundet (z. B. 4.3 → 4.5), für die Sterne-Anzeige. In der JSP: ${p.sterneGerundet} */
    public double getSterneGerundet() { return Math.round(sterne * 2) / 2.0; }

    /**
     * Setzt die Beschriftung auf dem Bild und gibt das Produkt selbst zurück.
     * So kann man es direkt beim Anlegen anhängen: new Produkt(...).mitBildText("ab 15 €")
     */
    public Produkt mitBildText(String text) {
        this.bildText = text;
        return this;
    }
}
