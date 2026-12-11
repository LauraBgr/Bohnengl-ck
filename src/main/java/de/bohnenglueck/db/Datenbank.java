package de.bohnenglueck.db;

import java.sql.Connection;
import java.sql.SQLException;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;

/**
 * Zugang zur MySQL-Datenbank über JNDI (Vorlesung Kap. 7: Namensdienst, Kap. 10: JDBC).
 *
 * Den Connection-Pool legt Tomcat an (META-INF/context.xml, Resource jdbc/bohnenglueck).
 * Diese Klasse sucht ihn nur unter seinem Namen im Namensdienst – sie kennt weder Adresse
 * noch Passwort. Ein Pool hält einige Verbindungen offen und verleiht sie; con.close() gibt die
 * Verbindung nur zurück, statt sie wirklich zu schließen. Das ist viel schneller als für jede
 * Anfrage neu zu MySQL zu verbinden.
 *
 * Benutzung in den DAO-Klassen:
 *   try (Connection con = Datenbank.verbindung()) { ... }
 * "try-with-resources" gibt die Verbindung am Ende automatisch zurück – auch bei einem Fehler.
 */
public final class Datenbank {

    /** Name der Ressource im JNDI-Namensdienst. java:comp/env ist der Bereich der eigenen Anwendung. */
    public static final String JNDI_NAME = "java:comp/env/jdbc/bohnenglueck";

    // volatile: Der einmal gefundene Pool ist sofort für alle Threads sichtbar
    private static volatile DataSource pool;

    /** Privater Konstruktor: Diese Klasse hat nur statische Methoden, Objekte davon braucht man nicht. */
    private Datenbank() { }

    /** Leiht eine Verbindung aus dem Pool. close() (per try-with-resources) gibt sie zurück. */
    public static Connection verbindung() throws SQLException {
        return pool().getConnection();
    }

    /** Der Pool aus dem Namensdienst; beim ersten Aufruf gesucht, danach gemerkt. */
    public static DataSource pool() {
        DataSource ds = pool;
        if (ds == null) {
            try {
                // InitialContext = Einstieg in den Namensdienst von Tomcat; lookup sucht nach Namen
                ds = (DataSource) new InitialContext().lookup(JNDI_NAME);
            } catch (NamingException e) {
                throw new DatenbankFehler("Datenquelle " + JNDI_NAME + " nicht gefunden (läuft die Anwendung in Tomcat?)", e);
            }
            pool = ds;
        }
        return ds;
    }
}
