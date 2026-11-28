package space.o4bit.projectasteria.ui.components
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import space.o4bit.projectasteria.AsteriaApplication
import space.o4bit.projectasteria.data.local.AsteroidEntity
import space.o4bit.projectasteria.data.model.AsteroidSortBy
import space.o4bit.projectasteria.data.repository.AsteroidRepository
import space.o4bit.projectasteria.ui.viewmodels.AsteroidUiState
import space.o4bit.projectasteria.ui.viewmodels.AsteroidViewModel
import java.util.Locale
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsteroidScreen(
    asteroidRepository: AsteroidRepository? = null,
    onSettingsClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val application = context.applicationContext as AsteriaApplication
    val repository = remember(asteroidRepository, application) {
        asteroidRepository ?: AsteroidRepository(
            asteroidDao = application.database.asteroidDao(),
            sortingPreferences = application.sortingPreferences
        )
    }
    val viewModel: AsteroidViewModel = viewModel(factory = AsteroidViewModel.Factory(repository))
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val sortBy by viewModel.sortBy.collectAsStateWithLifecycle()
    val sortDirection by viewModel.sortDirection.collectAsStateWithLifecycle()
    val hazardousOnly by viewModel.hazardousOnly.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val refreshError by viewModel.refreshError.collectAsStateWithLifecycle()
    var showSortSheet by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val listState = rememberSaveable(sortBy, sortDirection, hazardousOnly, saver = LazyListState.Saver) {
        LazyListState(0, 0)
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val isTablet = LocalConfiguration.current.smallestScreenWidthDp >= 600
    LaunchedEffect(Unit) {
        viewModel.refreshIfNeeded()
    }
    LaunchedEffect(refreshError) {
        refreshError?.let {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(it)
        }
    }
    var browserUrl by remember { mutableStateOf<String?>(null) }
    browserUrl?.let { url ->
        InAppBrowserDialog(
            url = url,
            onDismiss = { browserUrl = null }
        )
    }
    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        modifier = Modifier.padding(start = 12.dp),
                        text = "Near-Earth Objects",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(onClick = onSettingsClick) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            SortFilterHeader(
                sortLabel = sortBy.label,
                sortDirection = sortDirection,
                onOpenSortSheet = { showSortSheet = true },
                onToggleDirection = { viewModel.toggleDirection() },
                hazardousFilterSelected = hazardousOnly,
                onToggleHazardousFilter = { viewModel.toggleHazardousOnly() }
            )
            Box(modifier = Modifier.fillMaxSize()) {
                when (val state = uiState) {
                    is AsteroidUiState.Loading -> {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }
                    is AsteroidUiState.Error -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = state.message)
                            Spacer(Modifier.height(16.dp))
                            Button(onClick = { viewModel.refresh() }) {
                                Text("Retry")
                            }
                        }
                    }
                    is AsteroidUiState.Success -> {
                        if (state.asteroids.isEmpty()) {
                            Text(
                                text = if (hazardousOnly) "No hazardous objects found." else "No near-earth objects found.",
                                modifier = Modifier.align(Alignment.Center)
                            )
                        } else {
                            PullToRefreshBox(
                                isRefreshing = isRefreshing,
                                onRefresh = { viewModel.refresh() },
                                modifier = Modifier.fillMaxSize()
                            ) {
                                if (isTablet) {
                                    LazyVerticalGrid(
                                        columns = GridCells.Adaptive(minSize = 340.dp),
                                        contentPadding = PaddingValues(16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(16.dp),
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clipToBounds()
                                    ) {
                                        items(
                                            items = state.asteroids,
                                            key = { "${sortBy.name}_${sortDirection.name}_${hazardousOnly}_${it.id}" }
                                        ) { asteroid ->
                                            AsteroidCard(
                                                asteroid = asteroid,
                                                onClick = {
                                                    val raw = asteroid.nasaJplUrl
                                                    browserUrl = if (raw.startsWith("http://", ignoreCase = true)) {
                                                        raw.replaceFirst("http://", "https://", ignoreCase = true)
                                                    } else {
                                                        raw
                                                    }
                                                }
                                            )
                                        }
                                    }
                                } else {
                                    LazyColumn(
                                        state = listState,
                                        contentPadding = PaddingValues(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(16.dp),
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clipToBounds()
                                    ) {
                                        items(
                                            items = state.asteroids,
                                            key = { "${sortBy.name}_${sortDirection.name}_${hazardousOnly}_${it.id}" }
                                        ) { asteroid ->
                                            AsteroidCard(
                                                asteroid = asteroid,
                                                onClick = {
                                                    val raw = asteroid.nasaJplUrl
                                                    browserUrl = if (raw.startsWith("http://", ignoreCase = true)) {
                                                        raw.replaceFirst("http://", "https://", ignoreCase = true)
                                                    } else {
                                                        raw
                                                    }
                                                }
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
        if (showSortSheet) {
            SortOptionBottomSheet(
                options = AsteroidSortBy.entries,
                selectedOption = sortBy,
                getOptionLabel = { it.label },
                onOptionSelected = { viewModel.setSortBy(it) },
                onDismissRequest = { showSortSheet = false }
            )
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsteroidCard(
    asteroid: AsteroidEntity,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val diameterMin = asteroid.estimatedDiameterMinKm * 1000
    val diameterMax = asteroid.estimatedDiameterMaxKm * 1000
    val speed = asteroid.relativeVelocityKmh.toDoubleOrNull()
        ?.let { String.format(Locale.US, "%.0f", it) } ?: "Unknown"
    val distance = if (asteroid.missDistanceKm > 0.0 && asteroid.missDistanceKm < Double.MAX_VALUE)
        String.format(Locale.US, "%,.0f", asteroid.missDistanceKm)
    else "Unknown"
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale = animateFloatAsState(targetValue = if (isPressed) 0.95f else 1f, label = "scale")
    space.o4bit.projectasteria.ui.components.settings.AsteriaCard(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val s = scale.value
                scaleX = s
                scaleY = s
            }
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(24.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = asteroid.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (asteroid.isPotentiallyHazardous) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Potentially Hazardous",
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Hazardous",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Non-Hazardous",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Safe",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Close Approach: ${asteroid.closeApproachDate}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = String.format(Locale.US, "Est. Diameter: %.0fm - %.0fm", diameterMin, diameterMax),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Miss Distance: $distance km",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Relative Velocity: $speed km/h",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}