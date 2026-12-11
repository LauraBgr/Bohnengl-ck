package de.bohnenglueck.util;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import de.bohnenglueck.model.Bestellung;
import de.bohnenglueck.model.Position;
import de.bohnenglueck.model.Steuer;
import java.awt.Color;
import java.io.IOException;
import java.io.OutputStream;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Erzeugt die Rechnung zu einer Bestellung als PDF (Bibliothek OpenPDF).
 *
 * Enthält die Pflichtangaben einer Rechnung nach § 14 Abs. 4 UStG: Name und Anschrift von Verkäufer und Kunde,
 * Steuernummer, Rechnungsdatum, fortlaufende Rechnungsnummer, Menge und Art der Ware, Lieferdatum,
 * Entgelt getrennt nach Steuersätzen sowie Steuersatz und Steuerbetrag (Aufteilung siehe model/Steuer).
 * Die Steuernummer ist erfunden – deshalb steht „Demo“ auf dem Dokument.
 */
public final class Rechnung {

    private static final Color GOLD = new Color(0x6B, 0x44, 0x23);
    private static final Color HELL = new Color(0xF5, 0xEF, 0xE8);
    private static final NumberFormat EURO = NumberFormat.getCurrencyInstance(Locale.GERMANY);
    /** Erfundene Steuernummer des Cafés (Berliner Format), nur für die Demo. */
    static final String STEUERNUMMER = "37/123/45678";

    /** Privater Konstruktor: Diese Klasse hat nur statische Methoden, Objekte davon braucht man nicht. */
    private Rechnung() { }

    /** Schreibt die Rechnung als PDF in den Ausgabestrom (z. B. direkt in die HTTP-Antwort). */
    public static void schreiben(Bestellung b, OutputStream ziel) throws IOException {
        // Helvetica mit Windows-Zeichensatz: enthält Umlaute und das €-Zeichen, ohne eine Schriftdatei mitzuliefern
        BaseFont basis;
        try {
            basis = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.CP1252, BaseFont.NOT_EMBEDDED);
        } catch (DocumentException e) {
            throw new IOException(e);
        }
        Font normal = new Font(basis, 10);
        Font fett = new Font(basis, 10, Font.BOLD);
        Font titel = new Font(basis, 22, Font.BOLD, GOLD);
        Font klein = new Font(basis, 8, Font.NORMAL, Color.GRAY);

        Document doc = new Document(PageSize.A4, 56, 56, 56, 56);   // Ränder in Punkt (56 pt ≈ 2 cm)
        PdfWriter.getInstance(doc, ziel);
        doc.addTitle("Rechnung " + b.getBestellnummer());
        doc.addAuthor("Café Bohnenglück");
        doc.open();

        // 1. Kopf: Absender, Titel, Nummer und Datum
        doc.add(new Paragraph("Café Bohnenglück · Röstergasse 12 · 10115 Berlin · Steuernummer " + STEUERNUMMER, klein));
        Paragraph t = new Paragraph("Rechnung", titel);
        t.setSpacingBefore(18);
        doc.add(t);
        doc.add(new Paragraph("Rechnungsnummer: " + b.getBestellnummer() + "      Rechnungsdatum: " + b.getBestelltAmText(), normal));
        // Lieferdatum ist Pflicht; „entspricht dem Rechnungsdatum“ ist zulässig, wenn beides gleich ist
        doc.add(new Paragraph("Lieferdatum: entspricht dem Rechnungsdatum", normal));

        // 2. Empfänger
        Paragraph an = new Paragraph(b.getName() + "\n" + b.getStrasse() + " " + b.getHausnummer() + "\n" + b.getPlz() + " " + b.getOrt(), normal);
        an.setSpacingBefore(18);
        an.setSpacingAfter(18);
        doc.add(an);

        // 3. Tabelle mit den Positionen: Menge | Artikel | MwSt. | Einzelpreis | Summe (alles Bruttopreise)
        PdfPTable tabelle = new PdfPTable(new float[] { 1.4f, 6, 1.3f, 2, 2 });   // Spaltenbreiten im Verhältnis
        tabelle.setWidthPercentage(100);
        for (String kopf : new String[] { "Menge", "Artikel", "MwSt.", "Einzelpreis", "Summe" }) {
            PdfPCell c = zelle(kopf, fett, kopf.equals("Artikel") ? Element.ALIGN_LEFT : Element.ALIGN_RIGHT);
            c.setBackgroundColor(HELL);
            tabelle.addCell(c);
        }
        for (Position p : b.getPositionen()) {
            tabelle.addCell(zelle(String.valueOf(p.getMenge()), normal, Element.ALIGN_RIGHT));
            tabelle.addCell(zelle(p.getName(), normal, Element.ALIGN_LEFT));
            tabelle.addCell(zelle(p.getMwstText() + " %", normal, Element.ALIGN_RIGHT));
            tabelle.addCell(zelle(EURO.format(p.getEinzelpreis()), normal, Element.ALIGN_RIGHT));
            tabelle.addCell(zelle(EURO.format(p.getSumme()), normal, Element.ALIGN_RIGHT));
        }
        // 4. Summenzeilen
        summe(tabelle, "Warenwert", EURO.format(b.getWarenwert()), normal);
        if (b.getGutscheinCode() != null) summe(tabelle, "Gutschein " + b.getGutscheinCode(), "−" + EURO.format(b.getGutscheinRabatt()), normal);
        summe(tabelle, "Versand", b.getVersand() == 0 ? "kostenlos" : EURO.format(b.getVersand()), normal);
        summe(tabelle, "Gesamtbetrag", EURO.format(b.getGesamtpreis()), fett);
        doc.add(tabelle);

        // 5. Steueraufstellung nach § 14 UStG: pro Steuersatz Netto, Steuer und Brutto.
        //    Versand und Gutschein-Rabatt sind anteilig enthalten (siehe Steuer.aufteilen).
        Paragraph ueber = new Paragraph("Enthaltene Umsatzsteuer", fett);
        ueber.setSpacingBefore(18);
        ueber.setSpacingAfter(6);
        doc.add(ueber);
        PdfPTable steuer = new PdfPTable(new float[] { 3, 2, 2, 2 });
        steuer.setWidthPercentage(70);
        steuer.setHorizontalAlignment(Element.ALIGN_LEFT);
        for (String kopf : new String[] { "Steuersatz", "Netto", "Steuer", "Brutto" }) {
            PdfPCell c = zelle(kopf, fett, kopf.equals("Steuersatz") ? Element.ALIGN_LEFT : Element.ALIGN_RIGHT);
            c.setBackgroundColor(HELL);
            steuer.addCell(c);
        }
        boolean gutscheinVerkauft = false;
        for (Steuer.Zeile z : b.getSteuern()) {
            gutscheinVerkauft |= z.getSatz() == Steuer.KEINE;
            steuer.addCell(zelle(z.getSatz() == Steuer.KEINE ? "nicht steuerbar*" : z.getSatzText() + " %", normal, Element.ALIGN_LEFT));
            steuer.addCell(zelle(EURO.format(z.getNetto()), normal, Element.ALIGN_RIGHT));
            steuer.addCell(zelle(EURO.format(z.getSteuer()), normal, Element.ALIGN_RIGHT));
            steuer.addCell(zelle(EURO.format(z.getBrutto()), normal, Element.ALIGN_RIGHT));
        }
        doc.add(steuer);

        // 6. Fuß
        Paragraph fuss = new Paragraph("Bezahlt per " + b.getZahlungsart() + " (" + b.getZahlungsinfo() + "). Alle Preise inkl. MwSt.\n"
                + (gutscheinVerkauft ? "* Wertgutschein (Mehrzweckgutschein, § 3 Abs. 15 UStG): Die Umsatzsteuer fällt erst beim Einlösen an.\n" : "")
                + "Demo-Rechnung aus einem Studienprojekt (erfundene Steuernummer) – kein steuerlich gültiger Beleg.", klein);
        fuss.setSpacingBefore(24);
        doc.add(fuss);
        doc.close();
    }

    /** Eine Tabellenzelle mit Text, Schrift und Ausrichtung, nur mit Linie unten. */
    private static PdfPCell zelle(String text, Font schrift, int ausrichtung) {
        PdfPCell c = new PdfPCell(new Phrase(text, schrift));
        c.setHorizontalAlignment(ausrichtung);
        c.setBorder(Rectangle.BOTTOM);
        c.setBorderColor(Color.LIGHT_GRAY);
        c.setPadding(5);
        return c;
    }

    /** Eine Summenzeile: Beschriftung über vier Spalten, Betrag in der letzten. */
    private static void summe(PdfPTable tabelle, String text, String betrag, Font schrift) {
        PdfPCell links = zelle(text, schrift, Element.ALIGN_RIGHT);
        links.setColspan(4);
        tabelle.addCell(links);
        tabelle.addCell(zelle(betrag, schrift, Element.ALIGN_RIGHT));
    }
}
