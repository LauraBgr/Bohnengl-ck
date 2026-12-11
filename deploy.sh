#!/bin/bash
# Kopiert die frisch gebaute WAR nach Tomcat und startet Tomcat, falls er nicht läuft.
# Tomcat erkennt die neue Datei von selbst und lädt die App nach ein paar Sekunden neu.
set -e
TOMCAT=~/Downloads/apache-tomcat-10.1.61
WAR="$(dirname "$0")/target/bohnenglueck.war"

if [ ! -f "$WAR" ]; then
  echo "Keine WAR gefunden. Erst 'WAR bauen' ausführen."
  exit 1
fi

cp "$WAR" "$TOMCAT/webapps/bohnenglueck.war"
echo "WAR nach $TOMCAT/webapps kopiert."

if pgrep -f "catalina.base=$TOMCAT" > /dev/null; then
  echo "Tomcat läuft schon, die App wird automatisch neu geladen."
else
  "$TOMCAT/bin/startup.sh"
fi

sleep 5
open "http://localhost:8080/bohnenglueck/"
