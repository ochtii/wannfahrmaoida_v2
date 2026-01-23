package com.ochtii.wfmoida.ui.viewmodel

import android.app.Application
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.ochtii.wfmoida.WannfahrmaoidaApplication
import com.ochtii.wfmoida.data.models.Monitor
import com.ochtii.wfmoida.data.models.Station
import com.ochtii.wfmoida.data.repository.WienerLinienRepository
import com.ochtii.wfmoida.utils.LoggingUtility
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class DepartureViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = WienerLinienRepository()
    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(application)
    
    // Sichere Initialisierung mit Fallback
    private val userPreferencesRepository by lazy {
        try {
            (application as WannfahrmaoidaApplication).userPreferencesRepository
        } catch (e: Exception) {
            android.util.Log.e("DepartureViewModel", "Fehler beim Zugriff auf userPreferencesRepository", e)
            throw e
        }
    }
    
    private val logger by lazy {
        try {
            (application as WannfahrmaoidaApplication).logger
        } catch (e: Exception) {
            android.util.Log.e("DepartureViewModel", "Fehler beim Zugriff auf Logger", e)
            LoggingUtility.getInstance(application)
        }
    }

    private val _stations = MutableStateFlow<List<Station>>(emptyList())
    val stations: StateFlow<List<Station>> = _stations

    private val _nearbyStations = MutableStateFlow<List<Station>>(emptyList())
    val nearbyStations: StateFlow<List<Station>> = _nearbyStations

    private val _departures = MutableStateFlow<List<Monitor>>(emptyList())
    val departures: StateFlow<List<Monitor>> = _departures

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private var allStations = listOf<Station>()
    private var stationsLoaded = false

    init {
        // KEIN Logger-Call im init Block! Erst wenn lazy initialisiert
        android.util.Log.d("DepartureViewModel", "ViewModel initialisiert")
    }

    private fun loadStationsIfNeeded() {
        if (stationsLoaded || _isLoading.value) {
            logger.logDebug("DepartureViewModel", "Stationen bereits geladen oder werden geladen")
            return
        }
        loadStations()
    }

    private fun loadStations() {
        logger.logInfo("DepartureViewModel", "Lade Stationsliste...")
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val response = repository.getStationList()
                logger.logApiCall("getStationList", response.isSuccessful, "Response code: ${response.code()}")
                if (response.isSuccessful) {
                    allStations = response.body()?.data?.stations ?: emptyList()
                    _stations.value = allStations
                    stationsLoaded = true
                    logger.logInfo("DepartureViewModel", "Stationsliste geladen: ${allStations.size} Stationen")
                } else {
                    val errorMsg = "Fehler beim Laden der Haltestellen"
                    _error.value = errorMsg
                    logger.logError("DepartureViewModel", errorMsg)
                }
            } catch (e: Exception) {
                val errorMsg = "Exception beim Laden der Stationen: ${e.message}"
                _error.value = errorMsg
                logger.logException("DepartureViewModel", errorMsg, e)
            } finally {
                _isLoading.value = false
                logger.logDebug("DepartureViewModel", "Stations-Loading abgeschlossen")
            }
        }
    }

    fun loadAllStations() {
        logger.logInfo("DepartureViewModel", "loadAllStations aufgerufen")
        loadStationsIfNeeded()
        viewModelScope.launch {
            try {
                // Warte darauf, dass Stationen geladen werden
                while (!stationsLoaded && _isLoading.value) {
                    kotlinx.coroutines.delay(100)
                }
                if (stationsLoaded) {
                    _nearbyStations.value = _stations.value.take(10) // Zeige die ersten 10 Stationen
                    logger.logInfo("DepartureViewModel", "Zeige ${_nearbyStations.value.size} Stationen")
                }
            } catch (e: Exception) {
                val errorMsg = "Exception beim Laden aller Stationen: ${e.message}"
                _error.value = errorMsg
                logger.logException("DepartureViewModel", errorMsg, e)
            }
        }
    }

    fun findNearbyStations(userLocation: Location) {
        logger.logInfo("DepartureViewModel", "Suche nahe Stationen bei Location: ${userLocation.latitude}, ${userLocation.longitude}")
        loadStationsIfNeeded()
        viewModelScope.launch {
            try {
                // Warte darauf, dass Stationen geladen werden
                while (!stationsLoaded && _isLoading.value) {
                    kotlinx.coroutines.delay(100)
                }
                if (stationsLoaded) {
                    val radius = userPreferencesRepository.searchRadius.first()
                    logger.logDebug("DepartureViewModel", "Suchradius: $radius km")
                    val nearby = repository.findNearbyStations(_stations.value, userLocation.latitude, userLocation.longitude, radius.toDouble())
                    _nearbyStations.value = nearby
                    logger.logInfo("DepartureViewModel", "Gefunden: ${nearby.size} nahe Stationen")
                }
            } catch (e: Exception) {
                val errorMsg = "Fehler bei der Suche nach nahegelegenen Stationen: ${e.message}"
                logger.logException("DepartureViewModel", errorMsg, e)
            }
        }
    }

    fun loadDepartures(stationId: String) {
        logger.logInfo("DepartureViewModel", "Lade Abfahrten für Station: $stationId")
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val response = repository.getMonitor(stationId)
                logger.logApiCall("getMonitor", response.isSuccessful, "Station: $stationId, Response code: ${response.code()}")
                if (response.isSuccessful) {
                    val monitors = response.body()?.data?.monitors ?: emptyList()
                    _departures.value = monitors
                    logger.logInfo("DepartureViewModel", "Abfahrten geladen: ${monitors.size} Monitore")
                } else {
                    val errorMsg = "Fehler beim Laden der Abfahrten"
                    _error.value = errorMsg
                    logger.logError("DepartureViewModel", errorMsg)
                }
            } catch (e: Exception) {
                val errorMsg = "Exception beim Laden der Abfahrten: ${e.message}"
                _error.value = errorMsg
                logger.logException("DepartureViewModel", errorMsg, e)
            } finally {
                _isLoading.value = false
                logger.logDebug("DepartureViewModel", "Abfahrten-Loading abgeschlossen")
            }
        }
    }

    fun getLastLocation(onLocationReceived: (Location?) -> Unit) {
        logger.logInfo("DepartureViewModel", "Fordere letzte bekannte Location an")
        try {
            // Prüfe zuerst, ob Google Play Services verfügbar sind
            val gmsAvailable = com.google.android.gms.common.GoogleApiAvailability.getInstance()
                .isGooglePlayServicesAvailable(getApplication()) == com.google.android.gms.common.ConnectionResult.SUCCESS

            logger.logLocationEvent("Google Play Services Check", if (gmsAvailable) "Verfügbar" else "Nicht verfügbar")

            if (!gmsAvailable) {
                logger.logWarning("DepartureViewModel", "Google Play Services nicht verfügbar")
                onLocationReceived(null)
                return
            }

            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                if (location != null) {
                    logger.logLocationEvent("Location erhalten", "Lat: ${location.latitude}, Lng: ${location.longitude}, Accuracy: ${location.accuracy}m")
                    onLocationReceived(location)
                } else {
                    logger.logWarning("DepartureViewModel", "Keine letzte bekannte Location verfügbar")
                    onLocationReceived(null)
                }
            }.addOnFailureListener { exception ->
                logger.logException("DepartureViewModel", "Fehler beim Abrufen der Location", Exception(exception))
                onLocationReceived(null)
            }
        } catch (e: SecurityException) {
            logger.logException("DepartureViewModel", "SecurityException bei Location-Anfrage", e)
            onLocationReceived(null)
        } catch (e: Exception) {
            logger.logException("DepartureViewModel", "Unerwarteter Fehler bei Location-Anfrage", e)
            onLocationReceived(null)
        }
    }
}