/**
 * Service-Schicht (Business-Schicht) von Café Bohnenglück.
 *
 * Aufteilung nach der Vorlesung (Kap. 5 „MVC“, Folie 10, und Kap. 9 „Services“):
 * <ul>
 *   <li><b>Protokoll-Adapter</b> – Servlets (Paket web) und REST-Ressourcen (Paket rest) lesen die
 *       Parameter aus dem HTTP-Request, rufen einen Service auf und entscheiden, welche Seite bzw.
 *       welches JSON zurückgeht.</li>
 *   <li><b>Fachlicher Controller / Services</b> – dieses Paket: alle Geschäftsregeln (Plätze, Fristen,
 *       Gutscheine, Öffnungszeiten) und der Ablauf eines Vorgangs (prüfen → speichern → Mail).
 *       Services kennen kein HTTP; dieselbe Methode wird von der Website und vom REST-Service benutzt.</li>
 *   <li><b>Persistenz</b> – die DAOs (Paket db) mit JDBC.</li>
 * </ul>
 */
package de.bohnenglueck.service;
