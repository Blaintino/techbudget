package de.blaintino.techbudget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import de.blaintino.techbudget.ui.AusgabenTab
import de.blaintino.techbudget.ui.BudgetTab
import de.blaintino.techbudget.ui.WunschlisteTab
import de.blaintino.techbudget.ui.theme.TechbudgetTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val speicher by lazy { Speicher(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { TechbudgetTheme { App(speicher) } }
    }
}

/** Zeigt eine kurze Meldung, optional mit „Rückgängig“. */
typealias Melden = (text: String, rueckgaengig: (() -> Unit)?) -> Unit

private data class Tab(val titel: String, val icon: ImageVector)

private val TABS = listOf(
    Tab("Budget", Icons.Filled.AccountBalanceWallet),
    Tab("Ausgaben", Icons.AutoMirrored.Filled.ReceiptLong),
    Tab("Wunschliste", Icons.Filled.Star),
)

@Composable
fun App(speicher: Speicher) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val melden: Melden = { text, rueckgaengig ->
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val ergebnis = snackbar.showSnackbar(
                message = text,
                actionLabel = if (rueckgaengig != null) "Rückgängig" else null,
                duration = SnackbarDuration.Short,
            )
            if (ergebnis == SnackbarResult.ActionPerformed) rueckgaengig?.invoke()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar {
                TABS.forEachIndexed { i, t ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Icon(t.icon, contentDescription = null) },
                        label = { Text(t.titel) },
                    )
                }
            }
        },
    ) { innen ->
        val m = Modifier.padding(innen)
        when (tab) {
            0 -> BudgetTab(speicher, melden, m)
            1 -> AusgabenTab(speicher, melden, m)
            else -> WunschlisteTab(speicher, melden, m)
        }
    }
}
