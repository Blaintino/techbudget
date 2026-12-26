# Übergabe – Stand 2026-12-19

Für den nächsten Agenten (oder Menschen), der an Techbudget weiterarbeitet.
Bedienung steht in `README.md`, Regeln und Fallstricke in `CLAUDE.md`. Beides zuerst lesen.
Diese Datei fasst den aktuellen Stand, den Arbeitsablauf und offene Punkte zusammen.

## Kurz: Was ist das?

Private Android-App (Kotlin, Jetpack Compose, Material 3) für das jährliche Technik-Budget
eines einzelnen Nutzers (Samsung Galaxy S26 Ultra). Kein Server; einzige Berechtigung ist
Internet für die EZB-Wechselkurse. Alle Daten liegen in einer JSON-Datei im App-Speicher. Die Installation läuft
über Obtainium aus den GitHub-Releases von `Blaintino/techbudget` (öffentliches Repo).
Oberfläche, Commits und Doku sind auf Deutsch.

## Stand der Funktionen

| Bereich | Stand | Release |
|---|---|---|
| Budget-Tab: Rest groß, Balken, Eintragen mit „Rückgängig“, Budget ändern | fertig, im Emulator getestet | vor v6 |
| Ausgaben-Tab: nach Jahr gruppiert, Bearbeiten/Löschen mit „Rückgängig“ | fertig, im Emulator getestet | vor v6 |
| Wunschliste: Kosten, Link, Reihenfolge, „Gekauft“ → Ausgabe | fertig, im Emulator getestet | vor v6 |
| Export als .txt (Dateiauswahl) bzw. Teilen als Text | fertig | vor v6 |
| Wunschliste: Checkbox „eingeplant“, Karte heißt „Geplanter Rest“ | fertig, **nicht im Emulator getestet** | v6 |
| Übertrag des Vorjahresrests ins neue Jahr (ab 2027, auch negativ) | fertig, **nicht im Emulator getestet** | v8 |
| Fremdwährung beim Eintragen (EZB-Kurse, Umrechnung in €) | fertig, **nicht im Emulator getestet** | v11 |
| Einzahlungen (z. B. Geldgeschenke), Schalter in der Eintragsmaske | fertig, **nicht im Emulator getestet** | siehe Git-Log |

Die Releases v6 und v8 sind per Unit-Tests und CI-Build (Tests, Lint, signierte APK) geprüft,
aber nicht auf einem Gerät oder Emulator angeschaut. Die Lücken bei den Release-Nummern
kommen von CI-Läufen auf Feature-Branches: Diese erhöhen `run_number`, legen aber kein Release an.

## Fachliche Regeln (wichtig)

- **Beträge** sind immer Cent als `Long`, nie `Double`.
- **Jahr:** Das laufende Jahr kommt immer aus dem heutigen Datum (`heute().year` in
  `ui/Gemeinsam.kt`). Am 1.1. beginnt das neue Jahr von allein.
- **Budget pro Jahr:** `budgets[jahr]` überschreibt `standardBudgetCent` (2.000 €). Mit dem
  Stift im Budget-Tab ändert man nur das laufende Jahr:
  - Haken „Auch für die folgenden Jahre“ an: Der Betrag wird neuer Standard. Vergangene Jahre
    mit Ausgaben bekommen ihr altes Budget fest eingetragen („eingefroren“, `mitBudget`).
  - Haken aus: Der Betrag gilt nur für dieses Jahr.
- **Übertrag:** `restIn(j) = budgetFuer(j) + uebertragIn(j) − ausgegebenIn(j)` mit
  `uebertragIn(j) = restIn(j − 1)`. Das gilt ab `uebertragAb` (Standard 2027, also 2026 → 2027
  als erster Übertrag). Auch ein negativer Rest wird übertragen, das hat der Nutzer ausdrücklich
  so gewollt. Die Berechnung ist rekursiv: Wer eine alte Ausgabe ändert, ändert damit alle
  Folgejahre. Auch das ist gewollt.
- **Wunschliste:** Nur Wünsche mit `eingeplant == true` zählen in `summeWuensche()`,
  `geplanterRestIn()` und `restNachWuenschen()` (dort `null` für nicht eingeplante).
  Gerechnet wird immer gegen den Rest des laufenden Jahres, inklusive Übertrag.
- **Datenformat:** Neue Felder in `Daten`, `Ausgabe` und `Wunsch` bekommen immer einen
  Standardwert, damit alte JSON-Dateien lesbar bleiben (`ignoreUnknownKeys` ist an).
  Eine beschädigte Datei wird als `techbudget-defekt-<Zeit>.json` beiseitegelegt.

## Aufbau des Codes

```
app/src/main/java/de/blaintino/techbudget/
  Daten.kt        Datenmodell + alle Rechen-/Änderungsfunktionen (rein, ohne Android)
  Betrag.kt       Eingabe parsen („1.234,56“, „12.5“, „12 €“) und formatieren
  Export.kt       Text-Export mit Festbreiten-Tabellen
  Waehrung.kt     EZB-Kurse lesen, Fremdbetrag → Euro-Cent (BigDecimal)
  KursLader.kt    lädt die EZB-Datei (HttpURLConnection, Dispatchers.IO)
  Speicher.kt     Compose-State + atomares Schreiben von techbudget.json
  MainActivity.kt Scaffold mit drei Tabs, Snackbar-„Melden“ mit Rückgängig
  ui/BudgetTab.kt, AusgabenTab.kt, WunschlisteTab.kt, ExportMenue.kt
  ui/Gemeinsam.kt gemeinsame Felder (TitelFeld mit Autofokus-Verzögerung, BetragFeld, DatumFeld)
app/src/test/java/de/blaintino/techbudget/
  DatenTest.kt, BetragTest.kt, ExportTest.kt, WaehrungTest.kt   (59 Tests)
```

Grundsatz: Logik gehört in `Daten.kt`, `Betrag.kt` und `Export.kt` und bekommt dort Tests.
Die Composables rufen diese Funktionen nur auf. Änderungen laufen immer über
`speicher.aendern { it.mitXyz(...) }`, die Funktionen geben einen neuen `Daten`-Zustand zurück.

## Arbeitsablauf

1. Auf einem Branch `claude/...` arbeiten. Jeder Push dort startet die CI
   (`.github/workflows/build-apk.yml`: Tests, Lint, APK), aber ohne Release.
2. Erst nach Rückfrage beim Nutzer nach `main` mergen (bisher jeweils Fast-Forward).
   Ein Push auf `main` baut eine signierte APK und legt das Release `v<run_number>` an,
   das Obtainium dann anbietet.
3. Den Signatur-Keystore nie anfassen, neu erzeugen oder einchecken, und nie auf
   Debug-Signatur umstellen. Er liegt in den Repo-Secrets und ist derselbe wie bei den anderen
   Apps des Nutzers.

### Bauen und testen

Mit Android-SDK (lokal oder CI):

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug
```

**Ohne Android-SDK** (z. B. Cloud-Container, in dem `dl.google.com` gesperrt ist) lassen sich
die reinen Logik-Tests in einem kleinen JVM-Hilfsprojekt außerhalb des Repos laufen lassen.
So wurden v6 und v8 entwickelt:

```kotlin
// build.gradle.kts im Hilfsordner (dazu settings.gradle.kts mit rootProject.name = "jvmtest")
plugins {
    kotlin("jvm") version "2.2.0"
    kotlin("plugin.serialization") version "2.2.0"
}
repositories { mavenCentral() }
dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
    testImplementation("junit:junit:4.13.2")
}
sourceSets {
    main { kotlin.setSrcDirs(listOf("src")) }   // src/ enthält Symlinks auf Daten.kt, Betrag.kt, Export.kt, Waehrung.kt
    test { kotlin.setSrcDirs(listOf("<repo>/app/src/test/java")) }
}
```

Mit `gradle test` laufen dann alle Unit-Tests. Den Compose-Code prüft erst die CI. Deshalb
nach jedem Push abwarten, ob der Lauf grün ist:

```bash
gh api "repos/Blaintino/techbudget/actions/runs?branch=<branch>&per_page=1" --jq '.workflow_runs[0]|[.status,.conclusion]'
```

Export-Tests vergleichen exakte Leerzeichen. Die Ausgabe am besten einmal ausgeben lassen,
statt die Abstände zu raten.

## Offene Punkte / Ideen

- **Emulator- bzw. Gerätetest** für v6 (Checkbox, gedimmte Wünsche) und v8 (Übertragszeile im
  Budget-Tab, die erst ab 2027 erscheint; zum Testen die Systemzeit auf 2027 stellen) steht noch aus.
- Der Übertrag ist noch nicht im Ausgaben-Tab sichtbar. Dort steht nur der Rest pro Jahr,
  in den der Übertrag aber schon eingerechnet ist.
- Vergangene Jahre lassen sich in der Oberfläche nicht direkt mit einem Budget versehen, der
  Stift wirkt nur auf das laufende Jahr. Bisher war das nicht nötig.
- Emojis oder CJK-Zeichen in Titeln verschieben die Spalten im Text-Export (bekannt, akzeptiert).
- Fremdwährung gibt es nur beim Eintragen von Ausgaben, nicht bei Wünschen und nicht als freier Umrechner
  (so vom Nutzer gewählt). Den Test im Emulator mit echtem Netz hat noch niemand gemacht.
- Bewusst nicht vorhanden: Import, Cloud-Sync, Kategorien.
