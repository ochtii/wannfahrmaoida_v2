package com.ochtii.wannfahrmaoida_v2.data.repository

import com.ochtii.wannfahrmaoida_v2.data.api.RetrofitClient
import com.ochtii.wannfahrmaoida_v2.data.models.MonitorResponse
import com.ochtii.wannfahrmaoida_v2.data.models.Station
import com.ochtii.wannfahrmaoida_v2.data.models.StationListResponse
import retrofit2.Response

class WienerLinienRepository {

    private val apiService = RetrofitClient.apiService

    suspend fun getStationList(): Response<StationListResponse> {
        return apiService.getStationList()
    }

    suspend fun getMonitor(stationId: String): Response<MonitorResponse> {
        return apiService.getMonitor(stationId)
    }

    // Hilfsfunktion, um nahe Haltestellen zu finden
    fun findNearbyStations(stations: List<Station>, userLat: Double, userLng: Double, radiusKm: Double): List<Station> {
        return stations.filter { station ->
            val stationLat = station.properties.COORDINATES[1]
            val stationLng = station.properties.COORDINATES[0]
            val distance = calculateDistance(userLat, userLng, stationLat, stationLng)
            distance <= radiusKm
        }
    }

    private fun calculateDistance(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val earthRadius = 6371.0 // km
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                Math.sin(dLng / 2) * Math.sin(dLng / 2)
        val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
        return earthRadius * c
    }
}