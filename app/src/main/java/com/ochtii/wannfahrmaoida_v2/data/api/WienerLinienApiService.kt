package com.ochtii.wannfahrmaoida_v2.data.api

import com.ochtii.wannfahrmaoida_v2.data.models.MonitorResponse
import com.ochtii.wannfahrmaoida_v2.data.models.StationListResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface WienerLinienApiService {

    @GET("ogd_realtime/stationList")
    suspend fun getStationList(): Response<StationListResponse>

    @GET("ogd_realtime/monitor")
    suspend fun getMonitor(
        @Query("stationId") stationId: String
    ): Response<MonitorResponse>
}