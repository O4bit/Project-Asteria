package space.o4bit.projectasteria.ui.components

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import space.o4bit.projectasteria.AsteriaApplication
import space.o4bit.projectasteria.R
import space.o4bit.projectasteria.analytics.AnalyticsEvents
import space.o4bit.projectasteria.analytics.AnalyticsParams
import space.o4bit.projectasteria.analytics.LocalAnalyticsTracker
import space.o4bit.projectasteria.data.model.satellite.SatelliteCategory
import space.o4bit.projectasteria.data.model.satellite.SatelliteLiveState
import space.o4bit.projectasteria.data.repository.SatelliteRepository
import space.o4bit.projectasteria.ui.viewmodels.IssUpdateInterval
import space.o4bit.projectasteria.ui.viewmodels.IssViewModel
import space.o4bit.projectasteria.ui.viewmodels.SatelliteTrackerUiState
import space.o4bit.projectasteria.ui.viewmodels.SatelliteTrackerViewModel
import space.o4bit.projectasteria.widget.IssAppWidgetProvider
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IssScreen(
    viewModel: IssViewModel = viewModel(),
    satelliteRepository: SatelliteRepository? = null,
    onSettingsClick: () -> Unit = {},
    isActive: Boolean = true
) {
    val context = LocalContext.current
    val application = context.applicationContext as AsteriaApplication
    val analytics = LocalAnalyticsTracker.current
    val resolvedSatRepo = remember(satelliteRepository, application) {
        satelliteRepository ?: SatelliteRepository(application.database.satelliteElementDao())
    }
    val trackerViewModel: SatelliteTrackerViewModel = viewModel(
        factory = SatelliteTrackerViewModel.Factory(resolvedSatRepo)
    )

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val trackerState by trackerViewModel.uiState.collectAsStateWithLifecycle()
    var showSatellitePicker by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(isActive) {
        trackerViewModel.setActive(isActive)
    }

    LaunchedEffect(state.location) {
        trackerViewModel.updateLiveIssPosition(state.location)
    }

    val selectedSatellite = trackerState.selectedSatellite
    if (selectedSatellite != null) {
        val isTracked = trackerState.trackedNoradId == selectedSatellite.noradId
        SatelliteDetailSheet(
            satellite = selectedSatellite,
            isTracked = isTracked,
            onToggleTrack = {
                analytics.logEvent(
                    AnalyticsEvents.SATELLITE_TRACKED,
                    mapOf(
                        AnalyticsParams.NORAD_ID to selectedSatellite.noradId.toString(),
                        AnalyticsParams.SATELLITE_NAME to selectedSatellite.name,
                        AnalyticsParams.ENABLED to !isTracked
                    )
                )
                trackerViewModel.toggleTracking(selectedSatellite.noradId)
            },
            onDismiss = { trackerViewModel.dismissDetail() }
        )
    }

    if (showSatellitePicker) {
        SatellitePickerDialog(
            satellites = trackerState.visibleSatellites,
            selectedNoradId = trackerState.selectedNoradId ?: trackerState.trackedNoradId,
            onSelect = { sat ->
                analytics.logEvent(
                    AnalyticsEvents.SATELLITE_SELECTED,
                    mapOf(
                        AnalyticsParams.NORAD_ID to sat.noradId.toString(),
                        AnalyticsParams.SATELLITE_NAME to sat.name,
                        AnalyticsParams.SATELLITE_CATEGORY to sat.category.id
                    )
                )
                trackerViewModel.focusSatellite(sat.noradId)
                trackerViewModel.selectSatellite(sat.noradId)
                showSatellitePicker = false
            },
            onDismiss = { showSatellitePicker = false }
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        modifier = Modifier.padding(start = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Satellites",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (state.isLive || trackerState.visibleSatellites.isNotEmpty()) {
                            Spacer(Modifier.width(8.dp))
                            LivePulsingBadge(isActive = isActive)
                        }
                    }
                },
                actions = {
                    val currentInterval by viewModel.updateInterval.collectAsStateWithLifecycle()
                    var showIntervalMenu by remember { mutableStateOf(false) }
                    Box {
                        IconButton(onClick = { showIntervalMenu = true }) {
                            Icon(Icons.Default.Timer, contentDescription = "Update interval: ${currentInterval.label}")
                        }
                        DropdownMenu(
                            expanded = showIntervalMenu,
                            onDismissRequest = { showIntervalMenu = false }
                        ) {
                            Text(
                                text = "Update Interval",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                            HorizontalDivider()
                            IssUpdateInterval.entries.forEach { interval ->
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Text(
                                                interval.label,
                                                fontWeight = if (currentInterval == interval) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                    },
                                    onClick = {
                                        viewModel.setUpdateInterval(interval)
                                        showIntervalMenu = false
                                    },
                                    trailingIcon = if (currentInterval == interval) {{
                                        Icon(
                                            Icons.Default.MyLocation,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }} else null
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = {
                            val appWidgetManager = AppWidgetManager.getInstance(context)
                            val provider = ComponentName(context, IssAppWidgetProvider::class.java)
                            if (appWidgetManager.isRequestPinAppWidgetSupported) {
                                appWidgetManager.requestPinAppWidget(provider, null, null)
                            }
                        }
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.baseline_widgets_24),
                            contentDescription = "Add ISS Widget to Home Screen"
                        )
                    }
                    IconButton(
                        onClick = {
                            viewModel.refresh()
                            trackerViewModel.refresh(force = true)
                        }
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh satellites")
                    }
                    IconButton(onClick = onSettingsClick) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = trackerState.isRefreshing,
            onRefresh = {
                viewModel.refresh()
                trackerViewModel.refresh(force = true)
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item(key = "cat_all") {
                        FilterChip(
                            selected = trackerState.selectedCategory == null,
                            onClick = { trackerViewModel.selectCategory(null) },
                            label = { Text("All (${trackerState.satellites.size})") }
                        )
                    }
                    items(
                        items = SatelliteCategory.entries,
                        key = { it.id }
                    ) { category ->
                        FilterChip(
                            selected = trackerState.selectedCategory == category,
                            onClick = { trackerViewModel.selectCategory(category) },
                            label = { Text(category.label) }
                        )
                    }
                    item(key = "browse_sats") {
                        FilterChip(
                            selected = false,
                            onClick = { showSatellitePicker = true },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("Satellites (${trackerState.visibleSatellites.size})") }
                        )
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isTablet = maxWidth >= 680.dp
                    if (isTablet) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Earth3DGlobeView(
                                satellites = trackerState.visibleSatellites,
                                selectedNoradId = trackerState.selectedNoradId ?: trackerState.trackedNoradId,
                                trackedNoradId = trackerState.trackedNoradId,
                                onSatelliteSelected = { id ->
                                    val hit = trackerState.visibleSatellites.firstOrNull { it.noradId == id }
                                    analytics.logEvent(
                                        AnalyticsEvents.SATELLITE_SELECTED,
                                        mapOf(
                                            AnalyticsParams.NORAD_ID to id.toString(),
                                            AnalyticsParams.SATELLITE_NAME to (hit?.name ?: ""),
                                            AnalyticsParams.SATELLITE_CATEGORY to (hit?.category?.id ?: "")
                                        )
                                    )
                                    trackerViewModel.selectSatellite(id)
                                },
                                onUserDrag = { trackerViewModel.clearTracking() },
                                onResetCamera = {
                                    trackerViewModel.focusSatellite(trackerState.selectedNoradId ?: 25544)
                                },
                                isActive = isActive,
                                modifier = Modifier
                                    .weight(1.25f)
                                    .fillMaxHeight()
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
                            ) {
                                TrackedSatellitePanel(
                                    trackerState = trackerState,
                                    onInspectClick = { trackerViewModel.selectSatellite(it.noradId) },
                                    onBrowseClick = { showSatellitePicker = true },
                                    onTrackToggle = { trackerViewModel.toggleTracking(it.noradId) },
                                    onOpenInMaps = { openSatelliteInMaps(context, it) }
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Earth3DGlobeView(
                                satellites = trackerState.visibleSatellites,
                                selectedNoradId = trackerState.selectedNoradId ?: trackerState.trackedNoradId,
                                trackedNoradId = trackerState.trackedNoradId,
                                onSatelliteSelected = { id ->
                                    val hit = trackerState.visibleSatellites.firstOrNull { it.noradId == id }
                                    analytics.logEvent(
                                        AnalyticsEvents.SATELLITE_SELECTED,
                                        mapOf(
                                            AnalyticsParams.NORAD_ID to id.toString(),
                                            AnalyticsParams.SATELLITE_NAME to (hit?.name ?: ""),
                                            AnalyticsParams.SATELLITE_CATEGORY to (hit?.category?.id ?: "")
                                        )
                                    )
                                    trackerViewModel.selectSatellite(id)
                                },
                                onUserDrag = { trackerViewModel.clearTracking() },
                                onResetCamera = {
                                    trackerViewModel.focusSatellite(trackerState.selectedNoradId ?: 25544)
                                },
                                isActive = isActive,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 600.dp)
                                    .aspectRatio(1.06f)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 600.dp)
                            ) {
                                TrackedSatellitePanel(
                                    trackerState = trackerState,
                                    onInspectClick = { trackerViewModel.selectSatellite(it.noradId) },
                                    onBrowseClick = { showSatellitePicker = true },
                                    onTrackToggle = { trackerViewModel.toggleTracking(it.noradId) },
                                    onOpenInMaps = { openSatelliteInMaps(context, it) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackedSatellitePanel(
    trackerState: SatelliteTrackerUiState,
    onInspectClick: (SatelliteLiveState) -> Unit,
    onBrowseClick: () -> Unit,
    onTrackToggle: (SatelliteLiveState) -> Unit,
    onOpenInMaps: (SatelliteLiveState) -> Unit
) {
    val focused = trackerState.highlightedSatellite ?: return
    val isTracked = trackerState.trackedNoradId == focused.noradId

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable { onInspectClick(focused) },
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = focused.category.label.uppercase(Locale.US),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = focused.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FilledTonalButton(onClick = { onInspectClick(focused) }) {
                        Text("Inspect")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IssStatCard(
                        label = "Altitude",
                        value = String.format(Locale.US, "%.0f km", focused.altitudeKm),
                        icon = Icons.Default.Terrain,
                        modifier = Modifier.weight(1f)
                    )
                    IssStatCard(
                        label = "Velocity",
                        value = String.format(Locale.US, "%.2f km/s", focused.velocityKms),
                        icon = Icons.Default.Speed,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IssStatCard(
                        label = "Latitude",
                        value = String.format(Locale.US, "%.2f°", focused.latitude),
                        icon = Icons.Default.MyLocation,
                        modifier = Modifier.weight(1f)
                    )
                    IssStatCard(
                        label = "Longitude",
                        value = String.format(Locale.US, "%.2f°", focused.longitude),
                        icon = Icons.Default.Place,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onTrackToggle(focused) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isTracked) "Camera Locked" else "Track on Globe")
                    }
                    FilledTonalButton(
                        onClick = onBrowseClick,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("All Satellites")
                    }
                }
                OutlinedButton(
                    onClick = { onOpenInMaps(focused) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Place,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open in Maps")
                }
            }
        }
    }
}

@Composable
private fun SatellitePickerDialog(
    satellites: List<SatelliteLiveState>,
    selectedNoradId: Int?,
    onSelect: (SatelliteLiveState) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val filtered = remember(satellites, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            satellites
        } else {
            satellites.filter { sat ->
                sat.name.lowercase().contains(q) ||
                    sat.agency.lowercase().contains(q) ||
                    sat.noradId.toString().contains(q) ||
                    sat.category.label.lowercase().contains(q)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
                    .heightIn(max = 620.dp),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Active Satellites",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${satellites.size} orbiting objects tracked live",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }

                    AsteriaSearchBar(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "Search name, agency, or NORAD ID...",
                        searchContentDescription = null
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            items = filtered,
                            key = { it.noradId },
                            contentType = { "satellite_row" }
                        ) { sat ->
                            val isSelected = sat.noradId == selectedNoradId
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSelect(sat) },
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
                                },
                                border = BorderStroke(
                                    if (isSelected) 1.5.dp else 1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = if (sat.category == SatelliteCategory.STATIONS_AND_TELESCOPES) {
                                            Icons.Default.SatelliteAlt
                                        } else {
                                            Icons.Default.Public
                                        },
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sat.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${sat.orbitRegime} • ${String.format(Locale.US, "%.0f km", sat.altitudeKm)} • ${sat.agency}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IssStatCard(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier.border(
            0.5.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
            RoundedCornerShape(16.dp)
        ),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LivePulsingBadge(isActive: Boolean = true) {
    val alphaState = if (isActive) {
        val infiniteTransition = rememberInfiniteTransition(label = "liveBadge")
        infiniteTransition.animateFloat(
            initialValue = 1f,
            targetValue = 0.15f,
            animationSpec = infiniteRepeatable(
                animation = tween(700, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "liveDot"
        )
    } else {
        null
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .border(
                1.dp,
                MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                RoundedCornerShape(50)
            )
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier
                .size(7.dp)
                .graphicsLayer { alpha = alphaState?.value ?: 1f }
        ) {}
        Text(
            text = "LIVE",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.error,
            letterSpacing = 1.sp
        )
    }
}
