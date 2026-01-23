package com.ochtii.wannfahrmaoida_v2.ui.viewmodel

import android.app.Application
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.ochtii.wannfahrmaoida_v2.WannfahrmaoidaApplication
import com.ochtii.wannfahrmaoida_v2.data.models.Monitor
import com.ochtii.wannfahrmaoida_v2.data.models.Station
import com.ochtii.wannfahrmaoida_v2.data.repository.WienerLinienRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class DepartureViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = WienerLinienRepository()
    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(application)
    private val userPreferencesRepository = (application as WannfahrmaoidaApplication).userPreferencesRepository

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

    init {
        loadStations()
    }

    private fun loadStations() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val response = repository.getStationList()
                if (response.isSuccessful) {
                    allStations = response.body()?.data?.stations ?: emptyList()
                    _stations.value = allStations
                } else {
                    _error.value = "Fehler beim Laden der Haltestellen"
                }
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun findNearbyStations(userLocation: Location) {
        viewModelScope.launch {
            val radius = userPreferencesRepository.searchRadius.first()
            val nearby = repository.findNearbyStations(allStations, userLocation.latitude, userLocation.longitude, radius.toDouble())
            _nearbyStations.value = nearby
        }
    }

    fun loadDepartures(stationId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val response = repository.getMonitor(stationId)
                if (response.isSuccessful) {
                    _departures.value = response.body()?.data?.monitors ?: emptyList()
                } else {
                    _error.value = "Fehler beim Laden der Abfahrten"
                }
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun getLastLocation(onLocationReceived: (Location?) -> Unit) {
        try {
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                onLocationReceived(location)
            }.addOnFailureListener {
                onLocationReceived(null)
            }
        } catch (e: SecurityException) {
            onLocationReceived(null)
        }
    }
}