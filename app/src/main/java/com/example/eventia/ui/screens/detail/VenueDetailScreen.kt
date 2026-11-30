package com.example.eventia.ui.screens.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.eventia.domain.model.Event
import com.example.eventia.domain.model.Venue
import com.example.eventia.ui.components.DirectionsResult
import com.example.eventia.ui.components.EventCard
import com.example.eventia.ui.components.EventiaRemoteImage
import com.example.eventia.ui.components.LoadingStateBox
import com.example.eventia.ui.components.MessageStateBox
import com.example.eventia.ui.components.openDirections
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VenueDetailScreen(
    onBack: () -> Unit,
    onEventClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VenueDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val title = (uiState as? VenueDetailUiState.Success)?.venue?.name ?: "Detalle del lugar"
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(text = title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                }
            )
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(snackbarData = data)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val state = uiState) {
                is VenueDetailUiState.Loading -> {
                    LoadingStateBox(message = "Cargando detalle del lugar...")
                }

                is VenueDetailUiState.Error -> {
                    MessageStateBox(
                        title = "No se pudo cargar el lugar",
                        description = state.message,
                        actionLabel = "Reintentar",
                        onAction = viewModel::loadVenueDetail
                    )
                }

                is VenueDetailUiState.Success -> {
                    VenueDetailContent(
                        venue = state.venue,
                        events = state.events,
                        onEventClick = onEventClick,
                        onDirectionsResult = { result ->
                            coroutineScope.launch {
                                when (result) {
                                    is DirectionsResult.NoApp ->
                                        snackbarHostState.showSnackbar(
                                            "No se encontró ninguna aplicación de mapas instalada."
                                        )
                                    is DirectionsResult.NoLocationAvailable ->
                                        snackbarHostState.showSnackbar(
                                            "Este lugar no tiene coordenadas ni dirección disponibles."
                                        )
                                    is DirectionsResult.Success -> { /* nada que mostrar */ }
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun VenueDetailContent(
    venue: Venue,
    events: List<Event>,
    onEventClick: (Int) -> Unit,
    onDirectionsResult: (DirectionsResult) -> Unit
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            EventiaRemoteImage(
                imageUrl = venue.imageUrl,
                contentDescription = "Imagen de ${venue.name}",
                height = 200.dp
            )
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = venue.name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                if (!venue.address.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "Dirección",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = venue.address,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                if (!venue.openingHours.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = "Horario",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Horario: ${venue.openingHours}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                if (!venue.description.isNullOrBlank()) {
                    Text(
                        text = venue.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = {
                        val result = openDirections(
                            context = context,
                            lat = venue.lat,
                            lng = venue.lng,
                            name = venue.name,
                            address = venue.address
                        )
                        onDirectionsResult(result)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                    Text(text = "Cómo llegar")
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Próximos eventos aquí",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (events.isEmpty()) {
            item {
                Text(
                    text = "No hay próximos eventos programados en este lugar.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else {
            items(
                items = events,
                key = { it.id }
            ) { event ->
                EventCard(
                    event = event,
                    onClick = { onEventClick(event.id) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}
