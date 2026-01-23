package com.ochtii.wfmoida

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.ochtii.wfmoida.data.preferences.UserPreferencesRepository
import com.ochtii.wfmoida.utils.LoggingUtility
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * Initialisierungs-Status der Application
 */
data class InitializationState(
    val isInitialized: Boolean = false,
    val statusMessage: String = "App wird gestartet...",
    val progress: Float = 0f
)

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

    private val _initializationState = MutableStateFlow(InitializationState())
    val initializationState: StateFlow<InitializationState> = _initializationState.asStateFlow()

    override fun onCreate() {
        super.onCreate()

        try {
            // KRITISCH: Logger SOFORT initialisieren ohne State-Update
            // (State-Updates können zu früh beobachtet werden)
            logger = LoggingUtility.getInstance(this)
            android.util.Log.d("WfmoidaApp", "Logger initialisiert: ${logger.javaClass.simpleName}")
            
            // Schritt 1: Logger initialisieren (muss zuerst kommen)
            _initializationState.value = InitializationState(
                isInitialized = false,
                statusMessage = "Logger wird initialisiert...",
                progress = 0.2f
            )
            
            logger.logAppStart()

            logger.logInfo("Application", "Application onCreate gestartet")

            // Schritt 2: Repository initialisieren
            _initializationState.value = InitializationState(
                isInitialized = false,
                statusMessage = "Preferences werden geladen...",
                progress = 0.5f
            )
            
            userPreferencesRepository = UserPreferencesRepository(this)
            logger.logInfo("Application", "UserPreferencesRepository initialisiert")

            // Schritt 3: Theme aus Einstellungen laden und anwenden (synchron!)
            _initializationState.value = InitializationState(
                isInitialized = false,
                statusMessage = "Theme wird geladen...",
                progress = 0.7f
            )
            
            runBlocking {
                try {
                    val themeMode = userPreferencesRepository.themeMode.first()
                    AppCompatDelegate.setDefaultNightMode(themeMode)
                    logger.logInfo("Application", "Theme angewendet: $themeMode")
                } catch (e: Exception) {
                    logger.logException("Application", "Fehler beim Anwenden des Themes", e)
                }
            }

            logger.logInfo("Application", "Application onCreate erfolgreich abgeschlossen")

            // Schritt 4: Initialisierung abgeschlossen
            _initializationState.value = InitializationState(
                isInitialized = true,
                statusMessage = "Fertig!",
                progress = 1.0f
            )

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
