package com.example.frapperappmob

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.frapperappmob.canvas.ui.MainScreen
import com.example.frapperappmob.core.ui.theme.FrapperTheme
import com.example.frapperappmob.editor.ui.PhraseEditorScreen
import com.example.frapperappmob.settings.ui.SettingsScreen
import kotlinx.serialization.Serializable

@Serializable
object MainRoute

/** [firstRun]: nothing is saved yet, so there is nowhere to go back to. */
@Serializable
data class SettingsRoute(val firstRun: Boolean)

/** Phrase editor; [id] 0 makes a new phrase in [lang], otherwise the fields carry the phrase to edit. */
@Serializable
data class EditorRoute(
    val lang: String,
    val id: Int = 0,
    val target: String = "",
    val translate: String = "",
    val targetMask: String = "",
    val translateMask: String = "",
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settingsFlow = (application as App).container.settingsRepository.settings
        setContent {
            val settings by settingsFlow.collectAsStateWithLifecycle()
            // Blank until the first DataStore read; it takes a few milliseconds.
            settings?.let { s ->
                FrapperTheme(lang = s.lang) {
                    AppNavHost(firstRun = remember { s.connection == null })
                }
            }
        }
    }
}

@Composable
private fun AppNavHost(firstRun: Boolean) {
    val nav = rememberNavController()
    NavHost(nav, startDestination = if (firstRun) SettingsRoute(firstRun = true) else MainRoute) {
        composable<MainRoute> {
            MainScreen(
                onOpenSettings = { nav.navigate(SettingsRoute(firstRun = false)) },
                onCreate = { lang -> nav.navigate(EditorRoute(lang.code)) },
                onEdit = { p ->
                    nav.navigate(EditorRoute(p.lang.code, p.id, p.target, p.translate, p.targetMask, p.translateMask))
                },
            )
        }
        composable<EditorRoute> {
            PhraseEditorScreen(onClose = { nav.popBackStack() })
        }
        composable<SettingsRoute> {
            SettingsScreen(
                onBack = { nav.popBackStack() },
                onDone = {
                    nav.navigate(MainRoute) { popUpTo(nav.graph.id) { inclusive = true } }
                },
                onSignedOut = {
                    nav.navigate(SettingsRoute(firstRun = true)) { popUpTo(nav.graph.id) { inclusive = true } }
                },
            )
        }
    }
}
