package de.blaintino.techbudget.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import de.blaintino.techbudget.Betrag
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

val DATUM_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")

fun heute(): LocalDate = LocalDate.now()

fun datumText(iso: String): String = LocalDate.parse(iso).format(DATUM_FORMAT)

@Composable
fun TitelFeld(
    wert: String,
    aendern: (String) -> Unit,
    label: String = "Artikel",
    autoFokus: Boolean = false,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    val fokus = remember { FocusRequester() }
    val tastatur = LocalSoftwareKeyboardController.current
    // Im Dialog ist das Fenster beim ersten Frame noch nicht bereit: kurz warten,
    // sonst bekommt das Feld den Fokus, aber die Tastatur schreibt nicht hinein.
    if (autoFokus) LaunchedEffect(Unit) {
        delay(200)
        fokus.requestFocus()
        tastatur?.show()
    }
    OutlinedTextField(
        value = wert,
        onValueChange = aendern,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Next,
        ),
        modifier = modifier.focusRequester(fokus),
    )
}

/** Betragsfeld mit Dezimaltastatur; markiert ungültige Eingaben. */
@Composable
fun BetragFeld(
    wert: String,
    aendern: (String) -> Unit,
    label: String = "Betrag",
    imeAction: ImeAction = ImeAction.Done,
    fertig: () -> Unit = {},
    modifier: Modifier = Modifier.fillMaxWidth(),
    suffix: String = "€",
) {
    val ungueltig = wert.isNotBlank() && Betrag.parse(wert).let { it == null || it <= 0 }
    OutlinedTextField(
        value = wert,
        onValueChange = aendern,
        label = { Text(label) },
        suffix = { Text(suffix) },
        singleLine = true,
        isError = ungueltig,
        supportingText = if (ungueltig) ({ Text("Kein gültiger Betrag") }) else null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { fertig() }),
        modifier = modifier,
    )
}

/** Gültiger, positiver Betrag in Cent oder null. */
fun gueltigerBetrag(text: String): Long? = Betrag.parse(text)?.takeIf { it > 0 }

/** Datumsfeld: zeigt das Datum, Tippen öffnet die Kalenderauswahl. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatumFeld(datum: LocalDate, aendern: (LocalDate) -> Unit, modifier: Modifier = Modifier.fillMaxWidth()) {
    var offen by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedTextField(
            value = datum.format(DATUM_FORMAT),
            onValueChange = {},
            readOnly = true,
            label = { Text("Datum") },
            trailingIcon = { Icon(Icons.Filled.CalendarMonth, contentDescription = "Datum wählen") },
            modifier = Modifier.fillMaxWidth(),
        )
        // Durchsichtige Fläche über dem Feld, damit ein Tipp sicher den Dialog öffnet.
        Box(
            Modifier
                .matchParentSize()
                .clickable { offen = true },
        ) {}
    }
    if (offen) {
        val zustand = rememberDatePickerState(
            initialSelectedDateMillis = datum.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { offen = false },
            confirmButton = {
                TextButton(onClick = {
                    zustand.selectedDateMillis?.let {
                        aendern(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    offen = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { offen = false }) { Text("Abbrechen") } },
        ) { DatePicker(state = zustand) }
    }
}

/** Farbe für Restbeträge: rot, sobald das Budget überschritten ist. */
@Composable
fun restFarbe(cent: Long, normal: Color): Color =
    if (cent < 0) androidx.compose.material3.MaterialTheme.colorScheme.error else normal
