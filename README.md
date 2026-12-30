# TCG Help 8.2

Android-Bedienungshilfe für Pokémon TCG Pocket ab Android 11. Die App wertet Bildschirmbilder lokal aus. Sie kann Booster, Wunderwahl, Missionen, Geschenke und Solo-Kämpfe ansteuern. Die Texterkennung kann sich irren. Nur unter Aufsicht einsetzen. Automatisierung kann zur Kontosperre führen, die Wunderwahl kann Ausdauer verbrauchen.

## Bedienung

1. In der App **Erkennung testen** antippen. Der Test liest fünf künstliche Menüs ohne Eingaben im Spiel.
2. Nur eine TCG-Help-Bedienungshilfe aktivieren. Pocket im Hochformat auf der Startseite öffnen.
3. Im Overlay Aufgaben auswählen und bei Bedarf **Wiederholen** einschalten. Das Tempo verkürzt die Pausen der Automatik. Spielanimationen bleiben gleich.
4. Bei „Bitte Pocket-Startseite öffnen“ manuell zur Startseite wechseln. Bei Problemen die letzte Diagnose vor dem Teilen auf persönliche Daten prüfen.

## Build und Tests

Mit JDK 17, Gradle 8.9, Android SDK 35 und Bash im Projektordner ausführen.

```bash
bash test.sh
bash fetch-ocr-data.sh
gradle :app:assembleDebug
```

Der Download der deutschen und englischen OCR-Modelle wird per SHA-256 geprüft. Die Test-APK liegt unter `app/build/outputs/apk/debug/app-debug.apk` und verwendet die separate Paketkennung `de.gizmo.tcg.loop7.test`. Signaturschlüssel sind nicht enthalten.

Die Java-Tests prüfen die Entscheidungslogik, Menüwechsel und Loop-Auswahl. Ein vollständiger Test auf einem Android-Gerät mit dem echten Spiel steht aus. Die Android-Testattrappe unter tests/android-fixture ist nur für isolierte Emulatoren gedacht.

## Lizenz

Für die Zusammenstellung gilt die GPL v3. Die MIT-Hinweise für ursprüngliche Komponenten stehen in LICENSE-MIT. Weitere Quellen und Lizenztexte stehen in third-party.

## Wunderwahl in 8.1

Die Erkennung prüft das orange Ausdauersymbol, die mittige Kostenanzeige und die Ziffer 1. Sie kann damit ein Angebot für eine Einheit auch dann erkennen, wenn nur ein Ausdauersymbol sichtbar ist. Nach der Auswahl wird das Angebot nicht nochmals angetippt. Der Test verwendet künstliche Bilddaten. Ein lokales PNG des gleichen Layouts kann zusätzlich als Argument an WonderListTest übergeben werden. Die Android-Gesten und der vollständige Ablauf im Spiel sind nicht verifiziert.

## Wunderwahl in 8.2

Vor der Kartenwahl muss die App ein Angebot ausgewählt und den Folgebildschirm bestätigt haben. Ein Hinweis zur Kartenwahl oder fünf Karten allein reichen beim Einstieg nicht aus. Bei geöffneten Tagesmissionen sucht der Dienst den Rückweg zur Startseite. Fehlende Schritte erscheinen im Diagnoseverlauf. Der Test WonderRouteTest simuliert Menüfolgen mit Texten. Er prüft keine Android-Gesten.
