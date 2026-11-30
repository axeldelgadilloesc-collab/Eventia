package com.example.eventia.ui.screens.nearby

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.eventia.domain.model.Event
import com.example.eventia.ui.components.EventCard
import com.example.eventia.ui.components.LoadingStateBox
import com.example.eventia.ui.components.MessageStateBox
import com.example.eventia.ui.components.StatusBanner

@Composable
fun NearbyEventsTabContent(
    viewModel: NearbyEventsViewModel,
    listState: LazyListState,
    favoriteIds: Set<Int>,
    onEventClick: (Int) -> Unit,
    onFavoriteClick: (Event) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onPermissionResult(granted)
    }

    val requestLocationPermission: () -> Unit = {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    LaunchedEffect(Unit) {
        viewModel.syncPermissionAndLoadIfNeeded()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (state.isShowingCachedData) {
            StatusBanner(
                message = "Mostrando eventos guardados en caché; pueden estar desactualizados.",
                isWarning = true
            )
        }

        when {
            !state.hasPermission -> {
                val title = if (state.permissionDenied) {
                    "Permiso de ubicación denegado"
                } else {
                    "Eventos cerca de ti"
                }
                val description = if (state.permissionDenied) {
                    "No podemos calcular la distancia sin acceso a tu ubicación. Puedes seguir explorando eventos, lugares, mapa y favoritos normalmente, o volver a intentarlo."
                } else {
                    "Comparte tu ubicación para ver los eventos ordenados del más cercano al más lejano."
                }
                MessageStateBox(
                    title = title,
                    description = description,
                    actionLabel = if (state.permissionDenied) "Intentar de nuevo" else "Usar mi ubicación",
                    onAction = requestLocationPermission
                )
            }

            state.isLoading -> {
                LoadingStateBox(message = "Obteniendo tu ubicación y eventos cercanos...")
            }

            state.errorMessage != null -> {
                MessageStateBox(
                    title = "No se pudieron cargar los eventos cercanos",
                    description = state.errorMessage!!,
                    actionLabel = "Reintentar",
                    onAction = viewModel::refreshNearbyEvents
                )
            }

            state.nearbyEvents.isEmpty() -> {
                MessageStateBox(
                    title = "Sin eventos cercanos",
                    description = "No encontramos eventos con coordenadas válidas para calcular la distancia.",
                    actionLabel = "Actualizar ubicación",
                    onAction = viewModel::refreshNearbyEvents
                )
            }

            else -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${state.nearbyEvents.size} eventos ordenados por cercanía",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = viewModel::refreshNearbyEvents) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Actualizar")
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = state.nearbyEvents,
                        key = { it.event.id }
                    ) { nearby ->
                        EventCard(
                            event = nearby.event,
                            onClick = { onEventClick(nearby.event.id) },
                            isFavorite = nearby.event.id in favoriteIds,
                            onFavoriteClick = { onFavoriteClick(nearby.event) },
                            distanceLabel = "A ${nearby.formattedDistance}"
                        )
                    }
                }
            }
        }
    }
}
