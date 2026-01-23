package com.ochtii.wannfahrmaoida_v2.data.models

data class StationListResponse(
    val data: StationListData
)

data class StationListData(
    val stations: List<Station>
)

data class Station(
    val properties: StationProperties
)

data class StationProperties(
    val TITLE: String,
    val MUNICIPALITY: String,
    val DISTRICT: String,
    val COORDINATES: List<Double>, // [longitude, latitude]
    val STATION_ID: String
)