package com.example.eventia.ui.screens.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.eventia.ui.components.DirectionsResult
import com.example.eventia.ui.components.EventiaRemoteImage
import com.example.eventia.ui.components.LoadingStateBox
import com.example.eventia.ui.components.MessageStateBox
import com.example.eventia.ui.components.formatIsoDateTime
import com.example.eventia.ui.components.openDirections
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventDetailScreen(
    onBack: () -> Unit,
    onVenueClick: (Int) -> Unit,
    onRequireLogin: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: EventDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isFavorite by viewModel.isFavorite.collectAsStateWithLifecycle()
    val isAttendanceSubmitting by viewModel.isAttendanceSubmitting.collectAsStateWithLifecycle()
    val attendanceMessage by viewModel.attendanceMessage.collectAsStateWithLifecycle()
    val removedFavoriteForUndo by viewModel.removedFavoriteForUndo.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(viewModel) {
        viewModel.navigateToLoginEvent.collect {
            onRequireLogin()
        }
    }

    LaunchedEffect(attendanceMessage) {
        val message = attendanceMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearAttendanceMessage()
    }

    LaunchedEffect(removedFavoriteForUndo) {
        val removed = removedFavoriteForUndo ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = "Quitado de favoritos",
            actionLabel = "Deshacer",
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.restoreFavorite(removed)
        } else {
            viewModel.clearFavoriteUndo()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(text = "Detalle del evento") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                },
                actions = {
                    if (uiState is EventDetailUiState.Success) {
                        IconButton(onClick = viewModel::toggleFavorite) {
                            Icon(
                                imageVector = if (isFavorite) {
                                    Icons.Default.Favorite
                                } else {
                                    Icons.Default.FavoriteBorder
                                },
                                contentDescription = if (isFavorite) {
                                    "Quitar de favoritos"
                                } else {
                                    "Agregar a favoritos"
                                },
                                tint = if (isFavorite) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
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
                is EventDetailUiState.Loading -> {
                    LoadingStateBox(message = "Cargando detalle del evento...")
                }

                is EventDetailUiState.Error -> {
                    MessageStateBox(
                        title = "No se pudo cargar el evento",
                        description = state.message,
                        actionLabel = "Reintentar",
                        onAction = viewModel::loadEvent
                    )
                }

                is EventDetailUiState.Success -> {
                    EventDetailContent(
                        event = state.event,
                        isAttendanceSubmitting = isAttendanceSubmitting,
                        onAttendanceActionClick = viewModel::onAttendanceActionClick,
                        onVenueClick = onVenueClick,
                        onDirectionsResult = { result ->
                            coroutineScope.launch {
                                when (result) {
                                    is DirectionsResult.NoApp ->
                                        snackbarHostState.showSnackbar(
                                            "No se encontro ninguna aplicacion de mapas instalada."
                                        )
                                    is DirectionsResult.NoLocationAvailable ->
                                        snackbarHostState.showSnackbar(
                                            "Este lugar no tiene coordenadas ni direccion disponibles."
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
private fun EventDetailContent(
    event: Event,
    isAttendanceSubmitting: Boolean,
    onAttendanceActionClick: () -> Unit,
    onVenueClick: (Int) -> Unit,
    onDirectionsResult: (DirectionsResult) -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        EventiaRemoteImage(
            imageUrl = event.imageUrl,
            contentDescription = "Imagen de ${event.title}",
            height = 220.dp
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    text = event.category.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            Text(
                text = event.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DateRange,
                    contentDescription = "Fecha y hora",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                val dateText = if (!event.endsAt.isNullOrBlank()) {
                    "${formatIsoDateTime(event.startsAt)} - ${formatIsoDateTime(event.endsAt)}"
                } else {
                    formatIsoDateTime(event.startsAt)
                }
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Cupos disponibles",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                val spotsText = if (event.availableSpots > 0) {
                    "Cupos: ${event.availableSpots} de ${event.capacity} disponibles"
                } else {
                    "Sin cupos disponibles (0 de ${event.capacity})"
                }
                Text(
                    text = spotsText,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (event.isAttending == true) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Estas inscrito en este evento",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Card(
                onClick = { onVenueClick(event.venue.id) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "Lugar",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = event.venue.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (!event.venue.address.isNullOrBlank()) {
                            Text(
                                text = event.venue.address,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Ver detalle del lugar"
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    val result = openDirections(
                        context = context,
                        lat = event.venue.lat,
                        lng = event.venue.lng,
                        name = event.venue.name,
                        address = event.venue.address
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
                Text(text = "Como llegar")
            }

            if (event.isAttending == true) {
                OutlinedButton(
                    onClick = onAttendanceActionClick,
                    enabled = !isAttendanceSubmitting,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isAttendanceSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(text = "Cancelar inscripcion")
                    }
                }
            } else {
                val hasSpots = event.availableSpots > 0
                Button(
                    onClick = onAttendanceActionClick,
                    enabled = hasSpots && !isAttendanceSubmitting,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isAttendanceSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = if (hasSpots) "Inscribirme" else "Evento lleno"
                        )
                    }
                }
            }

            val fullDescription = event.description?.takeIf { it.isNotBlank() }
                ?: event.summary?.takeIf { it.isNotBlank() }
            if (fullDescription != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Descripcion",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = fullDescription,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
