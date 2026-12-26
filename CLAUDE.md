# Techbudget – Hinweise für Claude Code

Android-App (Kotlin, Jetpack Compose) für das jährliche Technik-Budget: Ausgaben eintragen, Liste
bearbeiten, Wunschliste mit geplantem Rest. Privater Gebrauch auf dem Samsung Galaxy S26 Ultra,
Installation per Obtainium (öffentliches Repo, Releases `v<N>`). Oberfläche, Texte, Commits und Doku auf Deutsch.
Bedienung und Aufbau: `README.md`. Aktueller Stand, Arbeitsablauf (auch Testen ohne Android-SDK) und offene
Punkte: `docs/UEBERGABE.md`.

- Angelegt am 2026-12-19 als eigenes Repo (wie WLAN-Pause/Quälgeist/Chip/Launcher), Toolchain aus
  `android-vorlage` bzw. `wlan-pause` übernommen: Gradle 9.8, AGP 9.4 mit eingebautem Kotlin (kein
  `kotlin-android`-Plugin), Versionen in `gradle/libs.versions.toml`, JDK 21 (lokal Android-Studio-JBR).
- Beträge immer in Cent (`Long`), nie `Double`. Logik gehört in `Daten.kt`/`Betrag.kt` (rein, JVM-testbar),
  nicht in die Composables. Neue Felder in `Daten`/`Ausgabe`/`Wunsch` mit Standardwert anlegen, damit alte
  JSON-Dateien weiter lesbar bleiben (`ignoreUnknownKeys` ist an).
- Budget pro Kalenderjahr: `budgets` (Jahr → Cent) überschreibt `standardBudgetCent`. Beim Ändern des
  Standards werden vergangene Jahre mit Ausgaben eingefroren (`mitBudget`), damit deren Rest gleich bleibt.
- Autofokus in Dialogen braucht die kurze Verzögerung in `TitelFeld` – ohne sie hat das Feld den Fokus,
  aber getippter Text kommt nicht an (im Emulator am 2026-12-19 gesehen).
- Export (2026-12-19): `Export.alsText()` erzeugt Festbreiten-Tabellen; Spalten werden über `padEnd`/`padStart`
  ausgerichtet, das funktioniert nur ohne Zeichen doppelter Breite (Emojis/CJK in Titeln verschieben die Spalten).
  Bewusst nur Export, kein Import. Speichern über die Dateiauswahl (`CreateDocument`, Modus `"wt"`), Teilen als
  `EXTRA_TEXT` – kein FileProvider nötig.
- Wunschliste (2026-12-19): „Projiziertes Budget“ heißt jetzt „Geplanter Rest“ (`geplanterRestIn`). Wünsche
  haben `eingeplant` (Standard `true`, Checkbox in der Liste); nur eingeplante zählen in Summe, geplanten Rest
  und „danach“ (`restNachWuenschen` liefert `null` für nicht eingeplante).
- Das laufende Jahr kommt immer aus dem heutigen Datum (`heute().year`); die Wunschliste rechnet stets gegen
  das laufende Jahr.
- Übertrag (2026-12-19, Wunsch des Nutzers): `restIn(j) = budgetFuer(j) + uebertragIn(j) − ausgegebenIn(j)`,
  `uebertragIn(j) = restIn(j − 1)` ab `uebertragAb` (Standard 2027), auch negativ. Rekursiv über die Jahre –
  ein geändertes Budget oder eine Ausgabe in einem alten Jahr wirkt sich also auf alle Folgejahre aus.
- Fremdwährung (2026-12-24): `Waehrung.kt` (rein, getestet) liest `eurofxref-daily.xml` der EZB per Regex;
  Kurse als Dezimaltext (`"1.0845"` = Einheiten pro 1 €), Umrechnung mit `BigDecimal`, nie `Double`. Kurse
  liegen zwischengespeichert in `Daten.kurse`, geladen wird höchstens einmal pro Tag (`geladenAm`), nur wenn in
  der Eintragsmaske eine Fremdwährung gewählt ist (`KursLader`, `HttpURLConnection`, einzige Berechtigung
  INTERNET). `Ausgabe.betragCent` bleibt Euro; `Ausgabe.fremd` hält Original, Kurs und EZB-Stand und entfällt,
  wenn der Euro-Betrag von Hand geändert wird. Nur beim Eintragen von Ausgaben, nicht bei Wünschen (so gewünscht).
- Einzahlungen (2026-12-26): `Ausgabe.einzahlung = true` (Standard `false`), damit Liste, Bearbeiten,
  Rückgängig, Fremdwährung und Export ohne zweite Liste funktionieren. `betragCent` bleibt positiv.
  `ausgegebenIn` zählt nur echte Ausgaben, `eingezahltIn` die Einzahlungen; `verfuegbarIn` = Budget +
  Übertrag + Einzahlungen. Wer `ausgaben` direkt summiert, muss `einzahlung` beachten.
- `.github/workflows/build-apk.yml`: signierte Release-APK aus den Repo-Secrets (gleicher Keystore wie die
  anderen Apps), nur auf `main` mit Secrets ein Release `v<run_number>`. Nie auf Debug-Signatur umstellen,
  Keystore nie einchecken oder neu erzeugen.
- Getestet am 2026-12-19 im Emulator (API 37): Eintragen + Rückgängig, Ausgaben bearbeiten/löschen,
  Wunschliste mit Projektion, „Gekauft“ → Ausgabe, Budget ändern. Checkbox „eingeplant“ (v6) und Übertrag (v8)
  nur per Unit-Tests/CI geprüft, noch nicht im Emulator.
