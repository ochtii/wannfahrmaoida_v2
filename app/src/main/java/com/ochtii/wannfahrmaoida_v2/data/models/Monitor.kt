package com.ochtii.wannfahrmaoida_v2.data.models

data class MonitorResponse(
    val data: MonitorData
)

data class MonitorData(
    val monitors: List<Monitor>
)

data class Monitor(
    val locationStop: LocationStop,
    val lines: List<Line>,
    val departures: Departures
)

data class LocationStop(
    val properties: LocationStopProperties
)

data class LocationStopProperties(
    val TITLE: String,
    val MUNICIPALITY: String,
    val COORDINATES: List<Double>
)

data class Line(
    val name: String,
    val towards: String,
    val direction: String,
    val richtungsId: String,
    val type: String
)

data class Departures(
    val departure: List<Departure>
)

data class Departure(
    val departureTime: DepartureTime,
    val vehicle: Vehicle?
)

data class DepartureTime(
    val timePlanned: String,
    val timeReal: String?,
    val countdown: Int
)

data class Vehicle(
    val towards: String,
    val direction: String,
    val name: String,
    val type: String
)