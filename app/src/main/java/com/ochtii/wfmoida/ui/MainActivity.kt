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
import com.ochtii.wfmoida.utils.LoggingUtility

/**
 * MainActivity - Haupt-Activity der Anwendung
 * 
 * Verwendet Jetpack Compose für die UI und hostet die komplette Navigation.
 * Das Theme wird dynamisch basierend auf den Benutzereinstellungen angewendet.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var logger: LoggingUtility

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            // Logger initialisieren
            logger = (application as WannfahrmaoidaApplication).logger
            logger.logActivityEvent("MainActivity", "onCreate gestartet")

            // Edge-to-Edge Layout aktivieren
            WindowCompat.setDecorFitsSystemWindows(window, false)
            logger.logInfo("MainActivity", "Edge-to-Edge Layout aktiviert")

            setContent {
                MainContent()
            }

            logger.logActivityEvent("MainActivity", "onCreate erfolgreich abgeschlossen")

        } catch (e: Exception) {
            logger.logException("MainActivity", "Kritischer Fehler in onCreate", e)
            throw e // Exception weiterwerfen
        }
    }

    override fun onStart() {
        super.onStart()
        logger.logActivityEvent("MainActivity", "onStart")
    }

    override fun onResume() {
        super.onResume()
        logger.logActivityEvent("MainActivity", "onResume")
    }

    override fun onPause() {
        logger.logActivityEvent("MainActivity", "onPause")
        super.onPause()
    }

    override fun onStop() {
        logger.logActivityEvent("MainActivity", "onStop")
        super.onStop()
    }

    override fun onDestroy() {
        logger.logActivityEvent("MainActivity", "onDestroy")
        super.onDestroy()
    }

    @Composable
    private fun MainContent() {
        val application = application as WannfahrmaoidaApplication
        val isDarkTheme by application.userPreferencesRepository.isDarkTheme.collectAsState(initial = false)
        val accentColor by application.userPreferencesRepository.accentColor.collectAsState(initial = "default")
        val highContrastEnabled by application.userPreferencesRepository.highContrastEnabled.collectAsState(initial = false)
        val largeTextEnabled by application.userPreferencesRepository.largeTextEnabled.collectAsState(initial = false)
        val colorBlindMode by application.userPreferencesRepository.colorBlindMode.collectAsState(initial = "none")
        val statusBarUsesAccentColor by application.userPreferencesRepository.statusBarUsesAccentColor.collectAsState(initial = false)
        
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
