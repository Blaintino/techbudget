package de.blaintino.techbudget.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.blaintino.techbudget.Ausgabe
import de.blaintino.techbudget.Betrag
import de.blaintino.techbudget.Waehrung
import de.blaintino.techbudget.Melden
import de.blaintino.techbudget.Speicher
import java.time.LocalDate

@Composable
fun AusgabenTab(speicher: Speicher, melden: Melden, modifier: Modifier) {
    val daten = speicher.daten
    var bearbeiteId by rememberSaveable { mutableStateOf<Long?>(null) }

    fun loeschen(a: Ausgabe) {
        speicher.aendern { it.ohneAusgabe(a.id) }
        melden("„${a.titel}“ gelöscht") { speicher.aendern { it.mitWiederhergestellterAusgabe(a) } }
    }

    Column(modifier.fillMaxSize()) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Ausgaben", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        ExportMenue(speicher, melden)
    }
    if (daten.ausgaben.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Text(
                "Noch keine Ausgaben. Trag im Tab „Budget“ die erste ein.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        val nachJahr = daten.ausgaben
            .sortedWith(compareByDescending<Ausgabe> { it.datum }.thenByDescending { it.id })
            .groupBy { it.jahr }
        LazyColumn(Modifier.fillMaxSize()) {
            nachJahr.forEach { (jahr, liste) ->
                item(key = "jahr-$jahr") {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Text("$jahr", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        Text(
                            "${Betrag.format(daten.ausgegebenIn(jahr))} · Rest ${Betrag.format(daten.restIn(jahr))}",
                            style = MaterialTheme.typography.titleSmall,
                            color = restFarbe(daten.restIn(jahr), MaterialTheme.colorScheme.onSurfaceVariant),
                        )
                    }
                }
                items(liste, key = { it.id }) { a ->
                    ListItem(
                        headlineContent = { Text(a.titel, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                        supportingContent = {
                            Text(datumText(a.datum) + (a.fremd?.let { " · ${Waehrung.format(it)}" } ?: ""))
                        },
                        trailingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    a.betragText(),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (a.einzahlung) MaterialTheme.colorScheme.primary else Color.Unspecified,
                                )
                                IconButton(onClick = { loeschen(a) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Löschen")
                                }
                            }
                        },
                        modifier = Modifier.clickable { bearbeiteId = a.id },
                    )
                    HorizontalDivider()
                }
            }
        }
    }

    }

    val bearbeite = daten.ausgaben.firstOrNull { it.id == bearbeiteId }
    if (bearbeite != null) {
        AusgabeDialog(
            ausgabe = bearbeite,
            schliessen = { bearbeiteId = null },
            speichern = { neu ->
                speicher.aendern { it.mitGeaenderterAusgabe(neu) }
                bearbeiteId = null
            },
            loeschen = {
                bearbeiteId = null
                loeschen(bearbeite)
            },
        )
    }
}

@Composable
private fun AusgabeDialog(
    ausgabe: Ausgabe,
    schliessen: () -> Unit,
    speichern: (Ausgabe) -> Unit,
    loeschen: () -> Unit,
) {
    var titel by rememberSaveable { mutableStateOf(ausgabe.titel) }
    var betrag by rememberSaveable { mutableStateOf(Betrag.alsEingabe(ausgabe.betragCent)) }
    var datumIso by rememberSaveable { mutableStateOf(ausgabe.datum) }
    val cent = gueltigerBetrag(betrag)
    val bereit = titel.isNotBlank() && cent != null
    val speichernWennBereit = {
        if (bereit) speichern(ausgabe.copy(titel = titel, betragCent = cent!!, datum = datumIso))
    }
    AlertDialog(
        onDismissRequest = schliessen,
        title = { Text(if (ausgabe.einzahlung) "Einzahlung bearbeiten" else "Ausgabe bearbeiten") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TitelFeld(titel, { titel = it }, label = if (ausgabe.einzahlung) "Wofür / von wem" else "Artikel")
                BetragFeld(betrag, { betrag = it }, fertig = speichernWennBereit)
                DatumFeld(LocalDate.parse(datumIso), { datumIso = it.toString() })
                ausgabe.fremd?.let { f ->
                    Text(
                        "Bezahlt: ${Waehrung.format(f)} (1 € = ${Waehrung.kursText(f.kurs)} ${f.waehrung}, " +
                            "EZB ${datumText(f.stand)}). Wird der Betrag geändert, entfällt diese Angabe.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = speichernWennBereit, enabled = bereit) { Text("Speichern") } },
        dismissButton = {
            Row {
                TextButton(onClick = loeschen) { Text("Löschen", color = MaterialTheme.colorScheme.error) }
                TextButton(onClick = schliessen) { Text("Abbrechen") }
            }
        },
    )
}
