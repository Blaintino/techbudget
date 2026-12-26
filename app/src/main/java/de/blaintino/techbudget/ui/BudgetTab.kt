package de.blaintino.techbudget.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.blaintino.techbudget.Betrag
import de.blaintino.techbudget.Fremdbetrag
import de.blaintino.techbudget.KursLader
import de.blaintino.techbudget.Kurse
import de.blaintino.techbudget.Waehrung
import de.blaintino.techbudget.Melden
import de.blaintino.techbudget.Speicher
import java.time.LocalDate

@Composable
fun BudgetTab(speicher: Speicher, melden: Melden, modifier: Modifier) {
    val daten = speicher.daten
    val jahr = heute().year
    val budget = daten.budgetFuer(jahr)
    val uebertrag = daten.uebertragIn(jahr)
    val eingezahlt = daten.eingezahltIn(jahr)
    val verfuegbar = daten.verfuegbarIn(jahr)
    val ausgegeben = daten.ausgegebenIn(jahr)
    val rest = daten.restIn(jahr)
    var budgetDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // --- Übersicht ---
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Verfügbar $jahr",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { budgetDialog = true }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Budget ändern")
                    }
                }
                Text(
                    Betrag.format(rest),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = restFarbe(rest, MaterialTheme.colorScheme.onPrimaryContainer),
                )
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { if (verfuegbar > 0) (ausgegeben.toFloat() / verfuegbar).coerceIn(0f, 1f) else 1f },
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    color = restFarbe(rest, MaterialTheme.colorScheme.primary),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "${Betrag.format(ausgegeben)} von ${Betrag.format(verfuegbar)} ausgegeben",
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (uebertrag != 0L || eingezahlt != 0L) {
                    Text(
                        buildString {
                            append("Budget ${Betrag.format(budget)}")
                            if (uebertrag != 0L) append(
                                (if (uebertrag > 0) " + " else " − ") +
                                    "Übertrag aus ${jahr - 1} ${Betrag.format(kotlin.math.abs(uebertrag))}",
                            )
                            if (eingezahlt != 0L) append(" + Einzahlungen ${Betrag.format(eingezahlt)}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        // --- Eintragen ---
        Eintragsmaske(
            kurse = daten.kurse,
            kurseGeladen = { k -> speicher.aendern { it.mitKursen(k) } },
        ) { titel, cent, datum, fremd, einzahlung ->
            speicher.aendern { it.mitAusgabe(titel, cent, datum, fremd, einzahlung) }
            val neu = speicher.daten.ausgaben.last()
            val info = if (fremd != null) " (${Betrag.format(cent)})" else ""
            val was = if (einzahlung) "eingezahlt" else "eingetragen"
            melden("„${neu.titel}“ $was$info") { speicher.aendern { it.ohneAusgabe(neu.id) } }
        }

        // --- Zuletzt ---
        val letzte = daten.ausgaben.sortedWith(compareByDescending<de.blaintino.techbudget.Ausgabe> { it.datum }.thenByDescending { it.id }).take(3)
        if (letzte.isNotEmpty()) {
            Text("Zuletzt", style = MaterialTheme.typography.titleSmall)
            Column {
                letzte.forEachIndexed { i, a ->
                    if (i > 0) HorizontalDivider()
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(a.titel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                datumText(a.datum),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            a.betragText(),
                            color = if (a.einzahlung) MaterialTheme.colorScheme.primary else Color.Unspecified,
                        )
                    }
                }
            }
        }
    }

    if (budgetDialog) {
        BudgetDialog(
            jahr = jahr,
            aktuell = budget,
            schliessen = { budgetDialog = false },
            speichern = { cent, alsStandard ->
                speicher.aendern { it.mitBudget(jahr, cent, alsStandard, it.jahre(jahr)) }
                budgetDialog = false
            },
        )
    }
}

/**
 * Eingabe einer Ausgabe, wahlweise in Fremdwährung: Dann wird mit dem
 * EZB-Kurs in Euro umgerechnet; die Kurse werden höchstens einmal am Tag
 * geladen und sonst aus dem Zwischenspeicher genommen.
 */
@Composable
private fun Eintragsmaske(
    kurse: Kurse?,
    kurseGeladen: (Kurse) -> Unit,
    eintragen: (String, Long, LocalDate, Fremdbetrag?, Boolean) -> Unit,
) {
    var einzahlung by rememberSaveable { mutableStateOf(false) }
    var titel by rememberSaveable { mutableStateOf("") }
    var betrag by rememberSaveable { mutableStateOf("") }
    var datumIso by rememberSaveable { mutableStateOf(heute().toString()) }
    var waehrung by rememberSaveable { mutableStateOf("EUR") }
    var laedt by remember { mutableStateOf(false) }
    var ladefehler by remember { mutableStateOf(false) }
    var versuch by remember { mutableStateOf(0) }
    val fokus = LocalFocusManager.current
    val fremdEingabe = waehrung != "EUR"

    LaunchedEffect(fremdEingabe, versuch) {
        if (!fremdEingabe || Waehrung.aktuell(kurse, heute())) return@LaunchedEffect
        laedt = true
        ladefehler = false
        try {
            kurseGeladen(KursLader.laden(heute()))
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            ladefehler = true
        } finally {
            laedt = false
        }
    }

    val eingabeCent = gueltigerBetrag(betrag)
    val kurs = if (fremdEingabe) kurse?.proEuro?.get(waehrung) else null
    val cent = when {
        eingabeCent == null -> null
        !fremdEingabe -> eingabeCent
        kurs != null -> Waehrung.inEuroCent(eingabeCent, kurs)
        else -> null
    }
    val bereit = titel.isNotBlank() && cent != null && cent > 0

    fun absenden() {
        if (!bereit) return
        val fremd = if (fremdEingabe && kurs != null && kurse != null)
            Fremdbetrag(eingabeCent!!, waehrung, kurs, kurse.stand) else null
        eintragen(titel, cent!!, LocalDate.parse(datumIso), fremd, einzahlung)
        titel = ""
        betrag = ""
        datumIso = heute().toString()
        waehrung = "EUR"
        einzahlung = false
        fokus.clearFocus()
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("Ausgabe" to false, "Einzahlung" to true).forEachIndexed { i, (text, wert) ->
                    SegmentedButton(
                        selected = einzahlung == wert,
                        onClick = { einzahlung = wert },
                        shape = SegmentedButtonDefaults.itemShape(index = i, count = 2),
                    ) { Text(text) }
                }
            }
            TitelFeld(titel, { titel = it }, label = if (einzahlung) "Wofür / von wem" else "Artikel")
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BetragFeld(
                    betrag, { betrag = it }, fertig = ::absenden,
                    suffix = if (fremdEingabe) waehrung else "€",
                    modifier = Modifier.weight(1f),
                )
                WaehrungsAuswahl(waehrung, Waehrung.auswahl(kurse)) { waehrung = it }
            }
            if (fremdEingabe) {
                val hinweis = when {
                    kurs != null && kurse != null -> buildString {
                        if (cent != null) append("≈ ${Betrag.format(cent)} · ")
                        append("1 € = ${Waehrung.kursText(kurs)} $waehrung (EZB ${datumText(kurse.stand)})")
                    }
                    laedt -> "EZB-Kurse werden geladen …"
                    kurse != null -> "Kein EZB-Kurs für $waehrung"
                    else -> "EZB-Kurse konnten nicht geladen werden"
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        hinweis,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    if (ladefehler && !laedt) TextButton(onClick = { versuch++ }) { Text("Erneut laden") }
                }
            }
            DatumFeld(LocalDate.parse(datumIso), { datumIso = it.toString() })
            Button(onClick = ::absenden, enabled = bereit, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text("Eintragen", Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
private fun BudgetDialog(
    jahr: Int,
    aktuell: Long,
    schliessen: () -> Unit,
    speichern: (Long, Boolean) -> Unit,
) {
    var text by rememberSaveable { mutableStateOf(Betrag.alsEingabe(aktuell)) }
    var alsStandard by rememberSaveable { mutableStateOf(true) }
    val cent = gueltigerBetrag(text)
    AlertDialog(
        onDismissRequest = schliessen,
        title = { Text("Budget $jahr") },
        text = {
            Column {
                BetragFeld(text, { text = it }, label = "Budget pro Jahr", fertig = {
                    if (cent != null) speichern(cent, alsStandard)
                })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = alsStandard, onCheckedChange = { alsStandard = it })
                    Text("Auch für die folgenden Jahre", style = MaterialTheme.typography.bodyMedium)
                }
                Text(
                    "Vergangene Jahre behalten ihr Budget.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { cent?.let { speichern(it, alsStandard) } }, enabled = cent != null) {
                Text("Speichern")
            }
        },
        dismissButton = { TextButton(onClick = schliessen) { Text("Abbrechen") } },
    )
}

@Composable
private fun WaehrungsAuswahl(aktuell: String, auswahl: List<String>, waehlen: (String) -> Unit) {
    var offen by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { offen = true }) { Text(aktuell) }
        DropdownMenu(expanded = offen, onDismissRequest = { offen = false }) {
            auswahl.forEach { code ->
                DropdownMenuItem(text = { Text(code) }, onClick = {
                    offen = false
                    waehlen(code)
                })
            }
        }
    }
}
