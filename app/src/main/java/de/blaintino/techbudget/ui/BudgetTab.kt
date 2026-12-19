package de.blaintino.techbudget.ui

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.blaintino.techbudget.Betrag
import de.blaintino.techbudget.Melden
import de.blaintino.techbudget.Speicher
import java.time.LocalDate

@Composable
fun BudgetTab(speicher: Speicher, melden: Melden, modifier: Modifier) {
    val daten = speicher.daten
    val jahr = heute().year
    val budget = daten.budgetFuer(jahr)
    val uebertrag = daten.uebertragIn(jahr)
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
                if (uebertrag != 0L) {
                    Text(
                        "Budget ${Betrag.format(budget)} " + (if (uebertrag > 0) "+ " else "− ") +
                            "Übertrag aus ${jahr - 1} ${Betrag.format(kotlin.math.abs(uebertrag))}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        // --- Eintragen ---
        Eintragsmaske { titel, cent, datum ->
            speicher.aendern { it.mitAusgabe(titel, cent, datum) }
            val neu = speicher.daten.ausgaben.last()
            melden("„${neu.titel}“ eingetragen") { speicher.aendern { it.ohneAusgabe(neu.id) } }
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
                        Text(Betrag.format(a.betragCent))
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

@Composable
private fun Eintragsmaske(eintragen: (String, Long, LocalDate) -> Unit) {
    var titel by rememberSaveable { mutableStateOf("") }
    var betrag by rememberSaveable { mutableStateOf("") }
    var datumIso by rememberSaveable { mutableStateOf(heute().toString()) }
    val fokus = LocalFocusManager.current
    val cent = gueltigerBetrag(betrag)
    val bereit = titel.isNotBlank() && cent != null

    fun absenden() {
        if (!bereit) return
        eintragen(titel, cent!!, LocalDate.parse(datumIso))
        titel = ""
        betrag = ""
        datumIso = heute().toString()
        fokus.clearFocus()
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Neue Ausgabe", style = MaterialTheme.typography.titleMedium)
            TitelFeld(titel, { titel = it })
            BetragFeld(betrag, { betrag = it }, fertig = ::absenden)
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
