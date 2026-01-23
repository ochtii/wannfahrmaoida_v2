package com.ochtii.wfmoida.utils

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.io.FileWriter
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Logging Utility für detaillierte Fehlerdiagnose
 * Speichert Logs kontinuierlich in eine Datei im internen Speicher
 */
class LoggingUtility private constructor(private val context: Context) {

    private val mutex = Mutex()
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
    private val logFile: File by lazy {
        File(context.filesDir, "app_logs.txt")
    }

    companion object {
        private const val TAG = "WfmoidaLogger"
        private var instance: LoggingUtility? = null

        fun getInstance(context: Context): LoggingUtility {
            return instance ?: synchronized(this) {
                instance ?: LoggingUtility(context.applicationContext).also { instance = it }
            }
        }
    }

    init {
        // Initialisiere Log-Datei
        try {
            if (!logFile.exists()) {
                logFile.createNewFile()
            }
            logInfo("LoggingUtility", "Logger initialisiert. Log-Datei: ${logFile.absolutePath}")
        } catch (e: IOException) {
            Log.e(TAG, "Fehler beim Erstellen der Log-Datei", e)
        }
    }

    /**
     * Loggt eine Info-Nachricht
     */
    fun logInfo(tag: String, message: String) {
        val logMessage = createLogMessage("INFO", tag, message)
        Log.i(TAG, logMessage)
        writeToFile(logMessage)
    }

    /**
     * Loggt eine Debug-Nachricht
     */
    fun logDebug(tag: String, message: String) {
        val logMessage = createLogMessage("DEBUG", tag, message)
        Log.d(TAG, logMessage)
        writeToFile(logMessage)
    }

    /**
     * Loggt eine Warnung
     */
    fun logWarning(tag: String, message: String) {
        val logMessage = createLogMessage("WARN", tag, message)
        Log.w(TAG, logMessage)
        writeToFile(logMessage)
    }

    /**
     * Loggt einen Fehler
     */
    fun logError(tag: String, message: String, throwable: Throwable? = null) {
        val logMessage = createLogMessage("ERROR", tag, message)
        Log.e(TAG, logMessage, throwable)
        writeToFile(logMessage)
        throwable?.let {
            writeToFile("StackTrace: ${it.stackTraceToString()}")
        }
    }

    /**
     * Loggt eine Exception detailliert
     */
    fun logException(tag: String, message: String, exception: Exception) {
        logError(tag, message, exception)
    }

    /**
     * Loggt App-Start-Ereignisse
     */
    fun logAppStart() {
        logInfo("AppLifecycle", "=== APP START ===")
        logInfo("AppLifecycle", "App Version: ${getAppVersion()}")
        logInfo("AppLifecycle", "Android Version: ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})")
        logInfo("AppLifecycle", "Device: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}")
        logInfo("AppLifecycle", "Log-Datei: ${logFile.absolutePath}")
    }

    /**
     * Loggt Activity-Ereignisse
     */
    fun logActivityEvent(activityName: String, event: String) {
        logInfo("ActivityLifecycle", "$activityName: $event")
    }

    /**
     * Loggt Location-bezogene Ereignisse
     */
    fun logLocationEvent(event: String, details: String? = null) {
        val message = "Location: $event${details?.let { " - $it" } ?: ""}"
        logInfo("LocationService", message)
    }

    /**
     * Loggt API-Aufrufe
     */
    fun logApiCall(endpoint: String, success: Boolean, details: String? = null) {
        val status = if (success) "SUCCESS" else "FAILED"
        val message = "API Call: $endpoint - $status${details?.let { " - $it" } ?: ""}"
        if (success) {
            logInfo("ApiService", message)
        } else {
            logWarning("ApiService", message)
        }
    }

    /**
     * Gibt den Pfad zur Log-Datei zurück
     */
    fun getLogFilePath(): String {
        return logFile.absolutePath
    }

    /**
     * Liest die letzten n Zeilen der Log-Datei
     */
    fun getRecentLogs(lines: Int = 100): String {
        return try {
            val allLines = logFile.readLines()
            val startIndex = maxOf(0, allLines.size - lines)
            allLines.subList(startIndex, allLines.size).joinToString("\n")
        } catch (e: IOException) {
            "Fehler beim Lesen der Log-Datei: ${e.message}"
        }
    }

    /**
     * Löscht die Log-Datei
     */
    fun clearLogs() {
        try {
            logFile.writeText("")
            logInfo("LoggingUtility", "Log-Datei wurde geleert")
        } catch (e: IOException) {
            logError("LoggingUtility", "Fehler beim Leeren der Log-Datei", e)
        }
    }

    private fun createLogMessage(level: String, tag: String, message: String): String {
        val timestamp = dateFormat.format(Date())
        return "$timestamp [$level] $tag: $message"
    }

    private fun writeToFile(message: String) {
        CoroutineScope(Dispatchers.IO).launch {
            mutex.withLock {
                try {
                    FileWriter(logFile, true).use { writer ->
                        writer.appendLine(message)
                    }
                } catch (e: IOException) {
                    Log.e(TAG, "Fehler beim Schreiben in Log-Datei", e)
                }
            }
        }
    }

    private fun getAppVersion(): String {
        return try {
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            "${packageInfo.versionName} (${packageInfo.versionCode})"
        } catch (e: Exception) {
            "Unknown"
        }
    }
}