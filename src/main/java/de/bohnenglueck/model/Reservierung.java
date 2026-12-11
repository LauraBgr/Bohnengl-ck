package de.bohnenglueck.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Eine Tischreservierung (Tabelle reservierung). Name und Kontakt erbt sie von Kontaktdaten.
 *
 * Regeln (als Konstanten, damit sie an EINER Stelle stehen und getestet werden können):
 * Ein Tisch ist ab der gewählten Uhrzeit 2 Stunden belegt. Reserviert werden kann in
 * halbstündigen Schritten, spätestens 2 Stunden vor Ladenschluss, höchstens 60 Tage im Voraus.
 */
public class Reservierung extends Kontaktdaten {

    /** Versionsnummer für die Serialisierung (siehe Vorlesung Kap. 2: Objekte serialisierbar machen). */
    private static final long serialVersionUID = 1L;

    public static final int DAUER_MINUTEN = 120;
    public static final int MAX_PERSONEN = 8;
    public static final int MAX_TAGE_VORAUS = 60;

    private static final Locale DE = Locale.GERMANY;
    private static final DateTimeFormatter DATUM_LANG = DateTimeFormatter.ofPattern("EEEE, d. MMMM yyyy", DE);
    private static final DateTimeFormatter UHR = DateTimeFormatter.ofPattern("HH:mm");

    private int id;
    private String nummer;
    private int tischId;
    private String tischName = "";
    private Integer kundeId;
    private LocalDate datum;
    private LocalTime uhrzeit;
    private int personen;
    private String anmerkungen = "";
    private LocalDateTime storniertAm;

    /** Öffnungszeiten wie im Footer: Mo–Fr 7–19 Uhr, Sa–So 9–18 Uhr. */
    public static LocalTime oeffnet(LocalDate tag) { return istWochenende(tag) ? LocalTime.of(9, 0) : LocalTime.of(7, 0); }
    /** Ladenschluss an diesem Tag (siehe oeffnet). */
    public static LocalTime schliesst(LocalDate tag) { return istWochenende(tag) ? LocalTime.of(18, 0) : LocalTime.of(19, 0); }

    /** Samstag oder Sonntag? (andere Öffnungszeiten) */
    private static boolean istWochenende(LocalDate tag) {
        return tag.getDayOfWeek() == DayOfWeek.SATURDAY || tag.getDayOfWeek() == DayOfWeek.SUNDAY;
    }

    /**
     * Alle möglichen Uhrzeiten an einem Tag: halbstündlich ab Öffnung bis 2 Stunden vor Schluss.
     * Ist der Tag heute, fallen Zeiten weg, die schon vorbei sind.
     */
    public static List<LocalTime> zeitfenster(LocalDate tag, LocalDateTime jetzt) {
        List<LocalTime> zeiten = new ArrayList<>();
        LocalTime letzte = schliesst(tag).minusMinutes(DAUER_MINUTEN);
        for (LocalTime t = oeffnet(tag); !t.isAfter(letzte); t = t.plusMinutes(30)) {
            if (tag.atTime(t).isAfter(jetzt)) zeiten.add(t);
        }
        return zeiten;
    }

    /** Überschneiden sich zwei Reservierungen am selben Tag? (beide dauern DAUER_MINUTEN) */
    public static boolean ueberschneiden(LocalTime a, LocalTime b) {
        long abstand = Math.abs(java.time.Duration.between(a, b).toMinutes());
        return abstand < DAUER_MINUTEN;
    }

    /** Liest ein Datum wie "2026-11-07" aus einem Formular, oder null, wenn es keins ist. */
    public static LocalDate datumAus(String text) {
        try {
            return text == null ? null : LocalDate.parse(text);
        } catch (java.time.format.DateTimeParseException e) {
            return null;
        }
    }

    /** Für das Datumsfeld: frühestens heute, spätestens in MAX_TAGE_VORAUS Tagen (Format JJJJ-MM-TT). */
    public static String getHeute() { return LocalDate.now().toString(); }
    /** Für das Datumsfeld: der letzte erlaubte Tag (heute + MAX_TAGE_VORAUS). */
    public static String getLetzterTag() { return LocalDate.now().plusDays(MAX_TAGE_VORAUS).toString(); }

    /** Darf an diesem Tag zu dieser Uhrzeit reserviert werden? */
    public static boolean erlaubt(LocalDate tag, LocalTime zeit, LocalDateTime jetzt) {
        if (tag.isBefore(jetzt.toLocalDate()) || tag.isAfter(jetzt.toLocalDate().plusDays(MAX_TAGE_VORAUS))) return false;
        return zeitfenster(tag, jetzt).contains(zeit);
    }

    /** Der Gast kann bis zum Beginn selbst stornieren. */
    public boolean isStornierbar(LocalDateTime jetzt) {
        return storniertAm == null && datum.atTime(uhrzeit).isAfter(jetzt);
    }
    public boolean isStornierbar() { return isStornierbar(LocalDateTime.now()); }
    public boolean isStorniert() { return storniertAm != null; }
    public boolean isVorbei() { return datum.atTime(uhrzeit).isBefore(LocalDateTime.now()); }

    public String getDatumLang() { return datum.format(DATUM_LANG); }
    public String getTag() { return datum.format(DateTimeFormatter.ofPattern("dd", DE)); }
    public String getMonat() { return datum.format(DateTimeFormatter.ofPattern("MMM", DE)).replace(".", ""); }
    public String getUhrzeitText() { return uhrzeit.format(UHR); }
    public String getBisText() { return uhrzeit.plusMinutes(DAUER_MINUTEN).format(UHR); }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getNummer() { return nummer; }
    public void setNummer(String nummer) { this.nummer = nummer; }
    public int getTischId() { return tischId; }
    public void setTischId(int tischId) { this.tischId = tischId; }
    public String getTischName() { return tischName; }
    public void setTischName(String tischName) { this.tischName = tischName; }
    public Integer getKundeId() { return kundeId; }
    public void setKundeId(Integer kundeId) { this.kundeId = kundeId; }
    public LocalDate getDatum() { return datum; }
    public void setDatum(LocalDate datum) { this.datum = datum; }
    public LocalTime getUhrzeit() { return uhrzeit; }
    public void setUhrzeit(LocalTime uhrzeit) { this.uhrzeit = uhrzeit; }
    public int getPersonen() { return personen; }
    public void setPersonen(int personen) { this.personen = personen; }
    public String getAnmerkungen() { return anmerkungen; }
    public void setAnmerkungen(String anmerkungen) { this.anmerkungen = anmerkungen; }
    public LocalDateTime getStorniertAm() { return storniertAm; }
    public void setStorniertAm(LocalDateTime storniertAm) { this.storniertAm = storniertAm; }
}
