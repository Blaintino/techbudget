package de.blaintino.techbudget.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import de.blaintino.techbudget.Export
import de.blaintino.techbudget.Melden
import de.blaintino.techbudget.Speicher

/**
 * Export-Knopf: Tabelle als .txt-Datei speichern (Android-Dateiauswahl, also
 * auch Downloads oder Drive) oder als Text an eine andere App teilen.
 */
@Composable
fun ExportMenue(speicher: Speicher, melden: Melden) {
    val context = LocalContext.current
    var offen by remember { mutableStateOf(false) }

    val speichern = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            // "wt": vorhandene Datei beim Überschreiben vollständig ersetzen
            context.contentResolver.openOutputStream(uri, "wt")!!.use {
                it.write(Export.alsText(speicher.daten, heute()).toByteArray(Charsets.UTF_8))
            }
            melden("Export gespeichert", null)
        } catch (e: Exception) {
            melden("Export fehlgeschlagen: ${e.message}", null)
        }
    }

    Box {
        IconButton(onClick = { offen = true }) {
            Icon(Icons.Filled.FileDownload, contentDescription = "Exportieren")
        }
        DropdownMenu(expanded = offen, onDismissRequest = { offen = false }) {
            DropdownMenuItem(
                text = { Text("Als .txt-Datei speichern") },
                leadingIcon = { Icon(Icons.Filled.FileDownload, contentDescription = null) },
                onClick = {
                    offen = false
                    speichern.launch(Export.dateiname(heute()))
                },
            )
            DropdownMenuItem(
                text = { Text("Als Text teilen") },
                leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
                onClick = {
                    offen = false
                    val senden = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, Export.dateiname(heute()).removeSuffix(".txt"))
                        putExtra(Intent.EXTRA_TEXT, Export.alsText(speicher.daten, heute()))
                    }
                    context.startActivity(Intent.createChooser(senden, "Techbudget exportieren"))
                },
            )
        }
    }
}
