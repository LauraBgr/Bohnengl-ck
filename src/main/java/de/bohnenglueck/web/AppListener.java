package de.bohnenglueck.web;

import com.mysql.cj.jdbc.AbandonedConnectionCleanupThread;
import de.bohnenglueck.db.Jpa;
import de.bohnenglueck.util.Mail;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Collections;

/**
 * Wird beim Starten und Beenden der Webanwendung aufgerufen.
 *
 * Beim Start: merkt sich eine Versionsnummer für das CSS (siehe contextInitialized).
 * Beim Beenden: räumt auf.
 * Der MySQL-Treiber steckt in unserer WAR-Datei. Wird die App gestoppt oder neu deployt,
 * müssen wir ihn wieder abmelden, sonst warnt Tomcat vor einem "Memory Leak".
 */
@WebListener
public class AppListener implements ServletContextListener {

    /**
     * Wird einmal beim Start aufgerufen. Die Seiten binden das CSS als style.css?v=<Startzeit> ein.
     * Nach jedem neuen Deployment ändert sich die Adresse, sodass der Browser (vor allem Safari)
     * nicht mehr eine alte, zwischengespeicherte style.css benutzt.
     */
    @Override
    public void contextInitialized(ServletContextEvent sce) {
        sce.getServletContext().setAttribute("version", Long.toString(System.currentTimeMillis(), 36));
    }

    /** Wird von Tomcat einmal aufgerufen, wenn die Anwendung beendet wird. */
    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        Jpa.beenden();                                          // JPA/Hibernate herunterfahren
        // Den Connection-Pool schließt Tomcat selbst (closeMethod in META-INF/context.xml)
        ClassLoader unserLoader = Thread.currentThread().getContextClassLoader();
        for (Driver treiber : Collections.list(DriverManager.getDrivers())) {
            if (treiber.getClass().getClassLoader() == unserLoader) {   // nur unsere eigenen Treiber
                try {
                    DriverManager.deregisterDriver(treiber);
                } catch (SQLException e) {
                    sce.getServletContext().log("Treiber konnte nicht abgemeldet werden", e);
                }
            }
        }
        AbandonedConnectionCleanupThread.checkedShutdown();   // Hintergrund-Thread des Treibers beenden
        Mail.beenden();                                         // Hintergrund-Thread für E-Mails beenden
    }
}
