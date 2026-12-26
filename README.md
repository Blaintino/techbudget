# Techbudget

Android-App für das jährliche Technik-Budget: Käufe schnell eintragen,
sehen, was noch übrig ist, und eine Wunschliste gegen das Restbudget
rechnen. Nur für den Eigengebrauch (Samsung Galaxy S26 Ultra, kein
Play Store), Installation per Obtainium.

## Bedienung

Drei Tabs:

1. **Budget** – verfügbarer Rest im laufenden Jahr (groß), Fortschritts­balken,
   darunter die Eintragungsmaske (oben *Ausgabe* oder *Einzahlung*, dann
   Artikel, Betrag, Datum – Datum ist „heute“ vorbelegt). „Eintragen“ oder Enter im Betragsfeld speichert;
   die Meldung unten bietet „Rückgängig“. Das Stift-Symbol ändert das Budget.
2. **Ausgaben** – alle Ausgaben nach Jahr gruppiert (mit Summe und Rest je
   Jahr). Antippen öffnet Bearbeiten (Artikel, Betrag, Datum, Löschen), der
   Papierkorb löscht direkt – beides mit „Rückgängig“.
3. **Wunschliste** – Wünsche mit Kosten und optionalem Link. Oben der
   **geplante Rest** (Rest minus alle eingeplanten Wünsche), bei jedem
   Eintrag „danach …“ = Rest, wenn die eingeplanten Wünsche von oben nach
   unten gekauft werden. Die Checkbox links plant einen Wunsch ein oder aus;
   abgewählte bleiben (gedimmt, „nicht eingeplant“) auf der Liste, zählen
   aber nicht mit. Neue Wünsche sind eingeplant.
   Menü (⋮): *Gekauft – als Ausgabe eintragen* (heute, verschwindet von der
   Liste), Bearbeiten, Nach oben/unten, Löschen. Das Pfeil-Symbol öffnet den
   Link im Browser (fehlendes `https://` wird ergänzt).

### Einzahlungen

Über den Schalter *Einzahlung* in der Eintragsmaske trägst du Geld ein, das
ins Budget kommt, z. B. ein Geldgeschenk. Es erhöht das Verfügbare des
Jahres, in dem es eingetragen ist, und geht damit auch in den Übertrag
ins nächste Jahr ein. In den Listen steht es mit „+“ und farbig; unter
dem Balken im Budget-Tab steht dann „Budget … + Einzahlungen …“.
Bearbeiten, Löschen und Fremdwährung funktionieren wie bei Ausgaben.

### Fremdwährung

In der Eintragsmaske steht neben dem Betrag die Währung (Standard EUR).
Wählst du z. B. USD, lädt die App die Referenzkurse der EZB
(`eurofxref-daily.xml`, höchstens einmal am Tag, danach aus dem
Zwischenspeicher, also auch offline mit dem letzten Stand). Darunter
steht „≈ 92,21 € · 1 € = 1,0845 USD (EZB 23.12.2026)“. Gespeichert wird
der Euro-Betrag; der Originalbetrag und der Kurs stehen zur Info in der
Ausgabenliste, im Bearbeiten-Dialog und im Export. Ändert man den
Euro-Betrag später von Hand, entfällt die Fremdwährungsangabe. Die
EZB-Kurse sind Referenzkurse; die Bank oder Kreditkarte rechnet meist
etwas anders ab, dann einfach den Betrag laut Abrechnung korrigieren.
Nach dem Eintragen springt die Währung wieder auf EUR.

### Export

Im Tab **Ausgaben** oben rechts (Download-Symbol):

- *Als .txt-Datei speichern* – Android-Dateiauswahl, Vorschlag
  `techbudget-<Datum>.txt` (z. B. in Downloads oder Drive).
- *Als Text teilen* – derselbe Text ans Teilen-Menü (Mail, Notizen …).

Inhalt: pro Jahr (neuestes zuerst) eine Tabelle Datum/Artikel/Betrag mit
Summe, dazu Budget/Ausgegeben/Rest; danach die Wunschliste mit Kosten,
Rest danach (bzw. „nicht eingeplant“) und Link sowie der geplante Rest. Spalten sind mit
Leerzeichen ausgerichtet, also für eine Festbreitenschrift gedacht
(Editor, Obsidian-Codeblock). UTF-8, nur Export – kein Import.

Beträge: „12,50“, „1.234,56“, „12.5“, „1500“ und „12 €“ gehen. Falsch
gesetzte Tausenderpunkte („1.5000“) werden abgelehnt.

### Budget

Standard **2.000 € pro Kalenderjahr**. Über den Stift lässt es sich ändern:

- *Auch für die folgenden Jahre* (Standard an): Der Betrag wird neuer
  Standard. Vergangene Jahre mit Ausgaben behalten ihr bisheriges Budget,
  damit sich deren Rest nicht nachträglich ändert.
- Haken aus: gilt nur für das laufende Jahr (z. B. einmalig mehr).

Am 1. Januar beginnt automatisch ein neues Jahr. Der Rest des Vorjahres
wird mitgenommen (ab 2027, 2026 ist das Startjahr): Übriges Geld kommt
dazu, ein überzogenes Jahr kürzt das nächste. Der Budget-Tab zeigt den
Übertrag unter dem Balken, der Export als eigene Zeile.

## Daten

Alles liegt lokal in `techbudget.json` im App-Speicher. Einzige
Berechtigung ist Internet, und zwar nur für die EZB-Wechselkurse (siehe
unten). Android-Backup (`allowBackup`) sichert die Datei
mit. Eine beschädigte Datei wird nicht überschrieben, sondern als
`techbudget-defekt-<Zeit>.json` beiseitegelegt.

## Technik

- Kotlin, Jetpack Compose (Material 3, Material-You-Farben),
  `kotlinx.serialization` für die JSON-Datei. `minSdk` 34, `targetSdk` 37.
- `Daten.kt`: Datenmodell und alle Rechen-/Änderungsfunktionen (rein, ohne
  Android – Unit-Tests in `DatenTest`). Beträge immer in Cent (`Long`).
- `Betrag.kt`: Eingabe lesen und als „1.234,56 €“ formatieren (`BetragTest`).
- `Waehrung.kt`: EZB-Datei lesen, umrechnen (`BigDecimal`, kaufmännisch
  gerundet), Auswahlliste (`WaehrungTest`); `KursLader.kt` lädt per
  `HttpURLConnection`.
- `Export.kt`: Text-Export mit Festbreiten-Tabellen (`ExportTest`); Menü
  in `ui/ExportMenue.kt` (`CreateDocument` bzw. `ACTION_SEND`).
- `Speicher.kt`: hält den Zustand für Compose und schreibt nach jeder
  Änderung atomar (Temp-Datei + Umbenennen).
- `ui/`: ein Composable pro Tab, gemeinsame Felder in `Gemeinsam.kt`.

## Bauen

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug
```

Lokal mit JDK 21 (Android-Studio-JBR als `JAVA_HOME`) und Android-SDK.

## Release und Installation

Jeder Push auf `main` baut per GitHub Actions eine signierte APK und legt
ein Release `v<Nummer>` an – vorausgesetzt, die Signatur-Secrets sind
hinterlegt (gleicher Keystore wie die anderen eigenen Apps):
`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`,
`ANDROID_KEY_PASSWORD`. Ohne Secrets entsteht nur eine Debug-APK als
Artefakt.

Obtainium: Repo-URL `https://github.com/Blaintino/techbudget`, kein Token und
kein Filter nötig (öffentliches Repo seit 2026-12-19).
