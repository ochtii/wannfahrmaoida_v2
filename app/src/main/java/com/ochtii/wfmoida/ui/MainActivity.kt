package com.ochtii.wfmoida.ui

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.compose.ui.graphics.toArgb
import com.ochtii.wfmoida.WannfahrmaoidaApplication
import com.ochtii.wfmoida.ui.navigation.AppNavigation
import com.ochtii.wfmoida.ui.theme.AndroidTemplateTheme
import com.ochtii.wfmoida.ui.screens.initialization.InitializationScreen
import com.ochtii.wfmoida.utils.LoggingUtility
import kotlinx.coroutines.flow.flowOf

/**
 * MainActivity - Haupt-Activity der Anwendung
 * 
 * Verwendet Jetpack Compose für die UI und hostet die komplette Navigation.
 * Das Theme wird dynamisch basierend auf den Benutzereinstellungen angewendet.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var logger: LoggingUtility

    override fun onCreate(savedInstanceState: Bundle?) {
        try {
            // KRITISCH: Warten bis Application bereit ist
            val app = application as? WannfahrmaoidaApplication
            if (app == null) {
                android.util.Log.e("MainActivity", "KRITISCH: Application ist nicht WannfahrmaoidaApplication!")
                super.onCreate(savedInstanceState)
                finish()
                return
            }
            
            // Warten bis Logger verfügbar ist
            var retries = 0
            while (retries < 50) {
                try {
                    logger = app.logger
                    break
                } catch (e: UninitializedPropertyAccessException) {
                    // Logger noch nicht bereit
                    Thread.sleep(20) // 20ms warten
                    retries++
                } catch (e: Exception) {
                    android.util.Log.e("MainActivity", "Fehler beim Zugriff auf Logger", e)
                    break
                }
            }
            
            if (!::logger.isInitialized) {
                android.util.Log.e("MainActivity", "Logger konnte nicht initialisiert werden nach ${retries * 20}ms")
                logger = LoggingUtility.getInstance(applicationContext)
            }
            
            super.onCreate(savedInstanceState)
            logger.logActivityEvent("MainActivity", "onCreate gestartet")

            // Edge-to-Edge Layout aktivieren
            WindowCompat.setDecorFitsSystemWindows(window, false)
            logger.logInfo("MainActivity", "Edge-to-Edge Layout aktiviert")
            
            // Wechsel vom Splash-Theme zum normalen Theme
            setTheme(com.ochtii.wfmoida.R.style.Theme_Wfmoida)

            setContent {
                MainContent()
            }

            logger.logActivityEvent("MainActivity", "onCreate erfolgreich abgeschlossen")

        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "Kritischer Fehler in onCreate", e)
            try {
                if (::logger.isInitialized) {
                    logger.logException("MainActivity", "Kritischer Fehler in onCreate", e)
                }
            } catch (logException: Exception) {
                android.util.Log.e("MainActivity", "Logging fehlgeschlagen", logException)
            }
            throw e // Exception weiterwerfen
        }
    }

    override fun onStart() {
        super.onStart()
        if (::logger.isInitialized) {
            logger.logActivityEvent("MainActivity", "onStart")
        }
    }

    override fun onResume() {
        super.onResume()
        if (::logger.isInitialized) {
            logger.logActivityEvent("MainActivity", "onResume")
        }
    }

    override fun onPause() {
        if (::logger.isInitialized) {
            logger.logActivityEvent("MainActivity", "onPause")
        }
        super.onPause()
    }

    override fun onStop() {
        if (::logger.isInitialized) {
            logger.logActivityEvent("MainActivity", "onStop")
        }
        super.onStop()
    }

    override fun onDestroy() {
        if (::logger.isInitialized) {
            logger.logActivityEvent("MainActivity", "onDestroy")
        }
        super.onDestroy()
    }

    @Composable
    private fun MainContent() {
        val app = try {
            application as? WannfahrmaoidaApplication
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "Fehler beim Cast zu WannfahrmaoidaApplication", e)
            null
        }
        
        if (app == null) {
            // Fallback UI wenn Application nicht verfügbar
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                // Minimale UI
            }
            return
        }
        
        // Initialisierungs-Status überwachen
        val initState by app.initializationState.collectAsState()
        
        if (!initState.isInitialized) {
            // Zeige Ladebildschirm während Initialisierung
            InitializationScreen(
                statusMessage = initState.statusMessage,
                progress = initState.progress
            )
            return
        }
        
        // Nach erfolgreicher Initialisierung: normale App-UI anzeigen
        val isDarkTheme by app.userPreferencesRepository.isDarkTheme.collectAsState(initial = false)
        val accentColor by app.userPreferencesRepository.accentColor.collectAsState(initial = "default")
        val highContrastEnabled by app.userPreferencesRepository.highContrastEnabled.collectAsState(initial = false)
        val largeTextEnabled by app.userPreferencesRepository.largeTextEnabled.collectAsState(initial = false)
        val colorBlindMode by app.userPreferencesRepository.colorBlindMode.collectAsState(initial = "none")
        val statusBarUsesAccentColor by app.userPreferencesRepository.statusBarUsesAccentColor.collectAsState(initial = false)
        
        AndroidTemplateTheme(
            darkTheme = isDarkTheme,
            accentColor = accentColor,
            highContrast = highContrastEnabled,
            largeText = largeTextEnabled,
            colorBlindMode = colorBlindMode
        ) {
            // Statusleiste-Farbe setzen
            val statusBarColor = if (statusBarUsesAccentColor) {
                MaterialTheme.colorScheme.primary.toArgb()
            } else {
                MaterialTheme.colorScheme.surface.toArgb()
            }
            window.statusBarColor = statusBarColor
            
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                AppNavigation()
            }
        }
    }
}
