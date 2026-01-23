package com.ochtii.wfmoida

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.ochtii.wfmoida.data.preferences.UserPreferencesRepository
import com.ochtii.wfmoida.utils.LoggingUtility
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Application-Klasse für wfmoida.
 *
 * Diese Klasse wird beim Start der App initialisiert und ist verantwortlich für:
 * - Initialisierung von App-weiten Komponenten
 * - Theme-Einstellungen anwenden
 * - Logging initialisieren
 * - Dependency Injection (bei Bedarf)
 */
class WannfahrmaoidaApplication : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    lateinit var userPreferencesRepository: UserPreferencesRepository
        private set

    lateinit var logger: LoggingUtility
        private set

    override fun onCreate() {
        super.onCreate()

        try {
            // Logger initialisieren (muss zuerst kommen)
            logger = LoggingUtility.getInstance(this)
            logger.logAppStart()

            logger.logInfo("Application", "Application onCreate gestartet")

            // Repository initialisieren
            userPreferencesRepository = UserPreferencesRepository(this)
            logger.logInfo("Application", "UserPreferencesRepository initialisiert")

            // Theme aus Einstellungen laden und anwenden
            applicationScope.launch {
                try {
                    val themeMode = userPreferencesRepository.themeMode.first()
                    AppCompatDelegate.setDefaultNightMode(themeMode)
                    logger.logInfo("Application", "Theme angewendet: $themeMode")
                } catch (e: Exception) {
                    logger.logException("Application", "Fehler beim Anwenden des Themes", e)
                }
            }

            logger.logInfo("Application", "Application onCreate erfolgreich abgeschlossen")

        } catch (e: Exception) {
            // Fallback-Logging falls Logger nicht initialisiert werden konnte
            android.util.Log.e("WfmoidaApplication", "Kritischer Fehler in onCreate", e)
            try {
                LoggingUtility.getInstance(this).logException("Application", "Kritischer Fehler in onCreate", e)
            } catch (logException: Exception) {
                android.util.Log.e("WfmoidaApplication", "Auch Logger-Initialisierung fehlgeschlagen", logException)
            }
            throw e // Exception weiterwerfen, damit App crasht und Fehler sichtbar wird
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        logger.logWarning("Application", "onLowMemory aufgerufen")
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        logger.logInfo("Application", "onTrimMemory aufgerufen, Level: $level")
    }
}
