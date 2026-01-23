package com.ochtii.wfmoida.ui.screens.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ochtii.wfmoida.data.models.Monitor
import com.ochtii.wfmoida.data.models.Station
import com.ochtii.wfmoida.ui.viewmodel.DepartureViewModel
import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.ochtii.wfmoida.WannfahrmaoidaApplication
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Home Screen - Abfahrtszeiten
 */
@Composable
fun HomeScreen(viewModel: DepartureViewModel = viewModel()) {
    val context = LocalContext.current
    val application = context.applicationContext as WannfahrmaoidaApplication
    val coroutineScope = rememberCoroutineScope()
    
    val departures by viewModel.departures.collectAsState()
    val nearbyStations by viewModel.nearbyStations.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val searchRadius by application.userPreferencesRepository.searchRadius.collectAsState(initial = 1.0f)

    var selectedStation by remember { mutableStateOf<Station?>(null) }
    var hasLocationPermission by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasLocationPermission = granted
        if (granted) {
            viewModel.getLastLocation { location ->
                location?.let {
                    viewModel.findNearbyStations(it)
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        hasLocationPermission = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasLocationPermission) {
            viewModel.getLastLocation { location ->
                location?.let {
                    viewModel.findNearbyStations(it)
                } ?: run {
                    // Fallback: Lade alle Stationen, wenn keine Location verfügbar
                    viewModel.loadAllStations()
                }
            }
        } else {
            // Fallback: Lade alle Stationen, wenn keine Berechtigung
            viewModel.loadAllStations()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Abfahrtszeiten",
                style = MaterialTheme.typography.headlineMedium
            )
            IconButton(onClick = {
                selectedStation?.let { viewModel.loadDepartures(it.properties.STATION_ID) }
            }) {
                Icon(Icons.Default.Refresh, contentDescription = "Aktualisieren")
            }
        }

        // Suchradius-Slider
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Umkreis:",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (searchRadius == 0f) "Alle Stationen" 
                               else "${String.format("%.1f", searchRadius)} km",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Slider(
                    value = searchRadius,
                    onValueChange = { newValue ->
                        // Runde auf 100m (0.1 km) Schritte
                        val roundedValue = (newValue * 10).roundToInt() / 10f
                        coroutineScope.launch {
                            application.userPreferencesRepository.setSearchRadius(roundedValue)
                        }
                    },
                    onValueChangeFinished = {
                        // Neu laden mit neuem Radius
                        if (hasLocationPermission) {
                            viewModel.getLastLocation { location ->
                                location?.let {
                                    viewModel.findNearbyStations(it)
                                }
                            }
                        }
                    },
                    valueRange = 0f..10.0f,
                    steps = 99, // 100 Schritte: 0.0, 0.1, 0.2, ..., 10.0
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "0 km",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "10 km",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (!hasLocationPermission) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Standortberechtigung erforderlich")
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = {
                        locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    }) {
                        Text("Berechtigung erteilen")
                    }
                }
            }
        } else if (nearbyStations.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (isLoading) {
                    CircularProgressIndicator()
                } else {
                    Text("Keine Haltestellen in der Nähe gefunden")
                }
            }
        } else {
            // Haltestellen-Auswahl
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(nearbyStations) { station ->
                    StationItem(
                        station = station,
                        isSelected = station == selectedStation,
                        onClick = {
                            selectedStation = station
                            viewModel.loadDepartures(station.properties.STATION_ID)
                        }
                    )
                }
            }

            // Abfahrten
            if (selectedStation != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Abfahrten: ${selectedStation?.properties?.TITLE}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))

                if (isLoading) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (departures.isNotEmpty()) {
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(departures.flatMap { it.departures.departure }) { departure ->
                            DepartureItem(departure = departure, line = departure.vehicle?.name ?: "")
                        }
                    }
                } else {
                    Text(
                        text = "Keine Abfahrten verfügbar",
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        error?.let {
            Snackbar(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(it)
            }
        }
    }
}

@Composable
fun StationItem(station: Station, isSelected: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                             else MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = station.properties.TITLE,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "${station.properties.MUNICIPALITY}, ${station.properties.DISTRICT}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun DepartureItem(departure: com.ochtii.wfmoida.data.models.Departure, line: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Linie
        Surface(
            color = MaterialTheme.colorScheme.primary,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.padding(end = 16.dp)
        ) {
            Text(
                text = line,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        // Richtung
        Text(
            text = departure.vehicle?.towards ?: "Unbekannt",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )

        // Countdown
        Text(
            text = "${departure.departureTime.countdown} min",
            style = MaterialTheme.typography.bodyLarge,
            color = if (departure.departureTime.countdown <= 5) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurface
        )
    }
}
