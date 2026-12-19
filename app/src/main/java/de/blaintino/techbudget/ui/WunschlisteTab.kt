package de.blaintino.techbudget.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import de.blaintino.techbudget.Betrag
import de.blaintino.techbudget.Melden
import de.blaintino.techbudget.Speicher
import de.blaintino.techbudget.Wunsch

/** Ergänzt fehlendes „https://“, damit auch „amazon.de/…“ als Link funktioniert. */
fun linkAlsUrl(link: String): String {
    val l = link.trim()
    return if (l.startsWith("http://", ignoreCase = true) || l.startsWith("https://", ignoreCase = true)) l
    else "https://$l"
}

@Composable
fun WunschlisteTab(speicher: Speicher, melden: Melden, modifier: Modifier) {
    val daten = speicher.daten
    val jahr = heute().year
    val rest = daten.restIn(jahr)
    val geplant = daten.geplanterRestIn(jahr)
    val restDanach = daten.restNachWuenschen(jahr)
    val context = LocalContext.current
    // null = kein Dialog, -1 = neuer Wunsch, sonst ID des bearbeiteten Wunsches
    var dialogId by rememberSaveable { mutableStateOf<Long?>(null) }

    fun oeffnen(w: Wunsch) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, linkAlsUrl(w.link).toUri()))
        } catch (_: ActivityNotFoundException) {
            melden("Keine App zum Öffnen des Links gefunden", null)
        }
    }

    Box(modifier.fillMaxSize()) {
        LazyColumn(contentPadding = PaddingValues(bottom = 96.dp)) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                ) {
                    Column(Modifier.padding(20.dp)) {
                        Text("Geplanter Rest $jahr", style = MaterialTheme.typography.titleMedium)
                        Text(
                            Betrag.format(geplant),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = restFarbe(geplant, MaterialTheme.colorScheme.onSecondaryContainer),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Verfügbar ${Betrag.format(rest)} − eingeplant ${Betrag.format(daten.summeWuensche())}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            if (daten.wuensche.isEmpty()) {
                item {
                    Text(
                        "Die Wunschliste ist leer. Füge mit „Wunsch“ etwas hinzu.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                    )
                }
            }
            itemsIndexed(daten.wuensche, key = { _, w -> w.id }) { i, w ->
                var menue by remember { mutableStateOf(false) }
                val danach = restDanach[i]
                // Abgewählte Wünsche gedimmt; Checkbox und Menü bleiben voll sichtbar.
                val dimmen = Modifier.alpha(if (w.eingeplant) 1f else 0.5f)
                ListItem(
                    leadingContent = {
                        Checkbox(
                            checked = w.eingeplant,
                            onCheckedChange = { an -> speicher.aendern { it.mitEingeplant(w.id, an) } },
                        )
                    },
                    headlineContent = {
                        Text(w.titel, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = dimmen)
                    },
                    supportingContent = {
                        if (danach != null) Text(
                            "danach ${Betrag.format(danach)}",
                            color = restFarbe(danach, MaterialTheme.colorScheme.onSurfaceVariant),
                        ) else Text("nicht eingeplant", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    },
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(Betrag.format(w.preisCent), style = MaterialTheme.typography.bodyLarge, modifier = dimmen)
                            if (w.link.isNotBlank()) {
                                IconButton(onClick = { oeffnen(w) }) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Link öffnen")
                                }
                            }
                            Box {
                                IconButton(onClick = { menue = true }) {
                                    Icon(Icons.Filled.MoreVert, contentDescription = "Mehr")
                                }
                                DropdownMenu(expanded = menue, onDismissRequest = { menue = false }) {
                                    DropdownMenuItem(text = { Text("Gekauft – als Ausgabe eintragen") }, onClick = {
                                        menue = false
                                        speicher.aendern { it.wunschGekauft(w.id, heute()) }
                                        val ausgabe = speicher.daten.ausgaben.last()
                                        melden("„${w.titel}“ als Ausgabe eingetragen") {
                                            speicher.aendern {
                                                it.ohneAusgabe(ausgabe.id).mitWiederhergestelltemWunsch(w, i)
                                            }
                                        }
                                    })
                                    DropdownMenuItem(text = { Text("Bearbeiten") }, onClick = {
                                        menue = false
                                        dialogId = w.id
                                    })
                                    if (i > 0) DropdownMenuItem(text = { Text("Nach oben") }, onClick = {
                                        menue = false
                                        speicher.aendern { it.verschiebeWunsch(w.id, -1) }
                                    })
                                    if (i < daten.wuensche.lastIndex) DropdownMenuItem(text = { Text("Nach unten") }, onClick = {
                                        menue = false
                                        speicher.aendern { it.verschiebeWunsch(w.id, 1) }
                                    })
                                    DropdownMenuItem(text = { Text("Löschen") }, onClick = {
                                        menue = false
                                        speicher.aendern { it.ohneWunsch(w.id) }
                                        melden("„${w.titel}“ gelöscht") {
                                            speicher.aendern { it.mitWiederhergestelltemWunsch(w, i) }
                                        }
                                    })
                                }
                            }
                        }
                    },
                    modifier = Modifier.clickable { dialogId = w.id },
                )
                HorizontalDivider()
            }
        }
        ExtendedFloatingActionButton(
            onClick = { dialogId = -1L },
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text("Wunsch") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
    }

    when (val id = dialogId) {
        null -> {}
        -1L -> WunschDialog(null, schliessen = { dialogId = null }) { titel, cent, link ->
            speicher.aendern { it.mitWunsch(titel, cent, link) }
            dialogId = null
        }
        else -> daten.wuensche.firstOrNull { it.id == id }?.let { w ->
            WunschDialog(w, schliessen = { dialogId = null }) { titel, cent, link ->
                speicher.aendern { it.mitGeaendertemWunsch(w.copy(titel = titel, preisCent = cent, link = link)) }
                dialogId = null
            }
        }
    }
}

@Composable
private fun WunschDialog(
    wunsch: Wunsch?,
    schliessen: () -> Unit,
    speichern: (String, Long, String) -> Unit,
) {
    var titel by rememberSaveable { mutableStateOf(wunsch?.titel ?: "") }
    var preis by rememberSaveable { mutableStateOf(wunsch?.let { Betrag.alsEingabe(it.preisCent) } ?: "") }
    var link by rememberSaveable { mutableStateOf(wunsch?.link ?: "") }
    val cent = gueltigerBetrag(preis)
    val bereit = titel.isNotBlank() && cent != null
    AlertDialog(
        onDismissRequest = schliessen,
        title = { Text(if (wunsch == null) "Neuer Wunsch" else "Wunsch bearbeiten") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TitelFeld(titel, { titel = it }, autoFokus = wunsch == null)
                BetragFeld(preis, { preis = it }, label = "Kosten", imeAction = ImeAction.Next)
                OutlinedTextField(
                    value = link,
                    onValueChange = { link = it },
                    label = { Text("Link (optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { if (bereit) speichern(titel, cent!!, link) }, enabled = bereit) {
                Text(if (wunsch == null) "Hinzufügen" else "Speichern")
            }
        },
        dismissButton = { TextButton(onClick = schliessen) { Text("Abbrechen") } },
    )
}
