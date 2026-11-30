package com.example.eventia.ui.screens.explore

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.eventia.domain.model.Event
import com.example.eventia.ui.components.EventCard
import com.example.eventia.ui.components.LoadingStateBox
import com.example.eventia.ui.components.MessageStateBox
import com.example.eventia.ui.components.StatusBanner
import com.example.eventia.ui.components.VenueCard
import com.example.eventia.ui.components.formatTimestamp
import com.example.eventia.ui.screens.catalog.EventCatalogUiState
import com.example.eventia.ui.screens.catalog.EventCatalogViewModel
import com.example.eventia.ui.screens.nearby.NearbyEventsTabContent
import com.example.eventia.ui.screens.nearby.NearbyEventsViewModel
import com.example.eventia.ui.screens.venues.VenueListUiState
import com.example.eventia.ui.screens.venues.VenueListViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    onEventClick: (Int) -> Unit,
    onVenueClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    catalogViewModel: EventCatalogViewModel = hiltViewModel(),
    venueListViewModel: VenueListViewModel = hiltViewModel(),
    nearbyViewModel: NearbyEventsViewModel = hiltViewModel()
) {
    val catalogState by catalogViewModel.uiState.collectAsStateWithLifecycle()
    val venueState by venueListViewModel.uiState.collectAsStateWithLifecycle()
    val venueSearchQuery by venueListViewModel.searchQuery.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val eventsListState = rememberLazyListState()
    val venuesListState = rememberLazyListState()
    val nearbyListState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(catalogState.nonBlockingError) {
        val message = catalogState.nonBlockingError
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            catalogViewModel.clearNonBlockingError()
        }
    }

    LaunchedEffect(catalogState.removedFavoriteForUndo) {
        val removed = catalogState.removedFavoriteForUndo ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = "Quitado de favoritos: ${removed.title}",
            actionLabel = "Deshacer",
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) {
            catalogViewModel.restoreFavorite(removed)
        } else {
            catalogViewModel.clearFavoriteUndo()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = "Explorar") },
                actions = {
                    IconButton(
                        onClick = {
                            when (selectedTab) {
                                0 -> catalogViewModel.refresh()
                                1 -> venueListViewModel.loadVenues()
                                else -> nearbyViewModel.refreshNearbyEvents()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Actualizar"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Eventos") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Lugares") }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Cercanos") }
                )
            }

            when (selectedTab) {
                0 -> EventsTabContent(
                    state = catalogState,
                    listState = eventsListState,
                    onSearchQueryChange = catalogViewModel::onSearchQueryChange,
                    onCategorySelected = catalogViewModel::onCategorySelected,
                    onClearFilters = catalogViewModel::clearFilters,
                    onRetry = catalogViewModel::refresh,
                    onEventClick = onEventClick,
                    onFavoriteClick = catalogViewModel::toggleFavorite
                )

                1 -> VenuesTabContent(
                    state = venueState,
                    searchQuery = venueSearchQuery,
                    onSearchQueryChange = venueListViewModel::onSearchQueryChange,
                    listState = venuesListState,
                    onRetry = venueListViewModel::loadVenues,
                    onVenueClick = onVenueClick
                )

                else -> NearbyEventsTabContent(
                    viewModel = nearbyViewModel,
                    listState = nearbyListState,
                    favoriteIds = catalogState.favoriteIds,
                    onEventClick = onEventClick,
                    onFavoriteClick = catalogViewModel::toggleFavorite
                )
            }
        }
    }
}

@Composable
private fun EventsTabContent(
    state: EventCatalogUiState,
    listState: LazyListState,
    onSearchQueryChange: (String) -> Unit,
    onCategorySelected: (Int?) -> Unit,
    onClearFilters: () -> Unit,
    onRetry: () -> Unit,
    onEventClick: (Int) -> Unit,
    onFavoriteClick: (Event) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        if (state.isOffline || state.isShowingCachedData) {
            val timestampSuffix = state.lastSyncedAt
                ?.let { formatTimestamp(it) }
                ?.takeIf { it.isNotBlank() }
                ?.let { " (última actualización: $it)" }
                .orEmpty()
            val bannerMessage = when {
                state.isOffline && state.isShowingCachedData ->
                    "Sin conexión. Mostrando datos guardados$timestampSuffix; pueden estar desactualizados."
                state.isOffline ->
                    "Sin conexión a Internet."
                else ->
                    "No se pudo actualizar. Mostrando datos guardados$timestampSuffix; pueden estar desactualizados."
            }
            StatusBanner(
                message = bannerMessage,
                isWarning = true,
                actionLabel = if (!state.isOffline) "Reintentar" else null,
                onAction = if (!state.isOffline) onRetry else null
            )
        }
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearchQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            placeholder = { Text("Buscar eventos...") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Buscar"
                )
            },
            trailingIcon = {
                if (state.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Borrar búsqueda"
                        )
                    }
                }
            },
            singleLine = true
        )

        if (state.categories.isNotEmpty() || state.hasActiveFilters) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = state.selectedCategoryId == null,
                            onClick = { onCategorySelected(null) },
                            label = { Text("Todas") }
                        )
                    }
                    items(
                        items = state.categories,
                        key = { it.id }
                    ) { category ->
                        FilterChip(
                            selected = state.selectedCategoryId == category.id,
                            onClick = { onCategorySelected(category.id) },
                            label = { Text(category.name) }
                        )
                    }
                }
                if (state.hasActiveFilters) {
                    TextButton(
                        onClick = onClearFilters,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text("Limpiar")
                    }
                }
            }
        }

        if (state.isRefreshing) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        Box(modifier = Modifier.fillMaxSize()) {
            when {
                state.isLoading -> {
                    LoadingStateBox(message = "Cargando eventos...")
                }

                state.errorMessage != null -> {
                    MessageStateBox(
                        title = "Error al cargar el catálogo",
                        description = state.errorMessage,
                        actionLabel = "Reintentar",
                        onAction = onRetry
                    )
                }

                state.isEmpty -> {
                    if (state.hasActiveFilters) {
                        MessageStateBox(
                            title = "Sin coincidencias",
                            description = "No se encontraron eventos con los filtros aplicados.",
                            actionLabel = "Limpiar filtros",
                            onAction = onClearFilters
                        )
                    } else {
                        MessageStateBox(
                            title = "No hay eventos disponibles",
                            description = "Cuando se publiquen próximos eventos aparecerán aquí.",
                            actionLabel = "Actualizar",
                            onAction = onRetry
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = state.events,
                            key = { it.id }
                        ) { event ->
                            EventCard(
                                event = event,
                                onClick = { onEventClick(event.id) },
                                isFavorite = event.id in state.favoriteIds,
                                onFavoriteClick = { onFavoriteClick(event) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VenuesTabContent(
    state: VenueListUiState,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    listState: LazyListState,
    onRetry: () -> Unit,
    onVenueClick: (Int) -> Unit
) {
    when (state) {
        is VenueListUiState.Loading -> {
            LoadingStateBox(message = "Cargando lugares...")
        }

        is VenueListUiState.Error -> {
            MessageStateBox(
                title = "Error al cargar lugares",
                description = state.message,
                actionLabel = "Reintentar",
                onAction = onRetry
            )
        }

        is VenueListUiState.Empty -> {
            MessageStateBox(
                title = "No hay lugares disponibles",
                description = "Aún no hay lugares registrados en el catálogo.",
                actionLabel = "Actualizar",
                onAction = onRetry
            )
        }

        is VenueListUiState.Success -> {
            Column(modifier = Modifier.fillMaxSize()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    placeholder = { Text("Buscar lugares...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Buscar"
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Borrar búsqueda"
                                )
                            }
                        }
                    },
                    singleLine = true
                )

                if (state.venues.isEmpty()) {
                    MessageStateBox(
                        title = "No se encontraron lugares",
                        description = "No hay lugares que coincidan con \"$searchQuery\".",
                        actionLabel = "Limpiar búsqueda",
                        onAction = { onSearchQueryChange("") }
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = state.venues,
                            key = { it.id }
                        ) { venue ->
                            VenueCard(
                                venue = venue,
                                onClick = { onVenueClick(venue.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}
