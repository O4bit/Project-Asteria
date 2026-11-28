package space.o4bit.projectasteria.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import space.o4bit.projectasteria.data.local.CelestialBodyEntity
import space.o4bit.projectasteria.data.repository.SolarSystemRepository
import space.o4bit.projectasteria.ui.viewmodels.CelestialSort
import space.o4bit.projectasteria.ui.viewmodels.SolarSystemUiState
import space.o4bit.projectasteria.ui.viewmodels.SolarSystemViewModel

private data class CelestialFilterOption(
    val id: String,
    val title: String,
    val description: String,
    val icon: ImageVector
)

private val celestialFilterOptions = listOf(
    CelestialFilterOption("All", "All Objects", "Show all celestial bodies in the database", Icons.Default.Public),
    CelestialFilterOption("Planets", "Major Planets", "The 8 primary planets of our Solar System", Icons.Default.Language),
    CelestialFilterOption("Dwarf Planets", "Dwarf Planets", "Pluto, Ceres, Eris, Haumea, Makemake, Sedna, and others", Icons.Default.Adjust),
    CelestialFilterOption("Moons", "Moons", "Natural satellites orbiting planets and dwarf planets", Icons.Default.DarkMode),
    CelestialFilterOption("Stars", "Stars", "The Sun, Alpha Centauri, Betelgeuse, Rigel, and notable stars", Icons.Default.Star),
    CelestialFilterOption("Exoplanets", "Exoplanets", "Confirmed planets orbiting other stars, including habitable worlds", Icons.Default.Explore),
    CelestialFilterOption("Deep Sky", "Deep Sky Objects", "Galaxies, nebulae, star clusters, and black holes", Icons.Default.BlurOn),
    CelestialFilterOption("Asteroids", "Asteroids & Comets", "Small bodies, NEOs, interstellar visitors, and comets", Icons.Default.Grain)
)

private data class CelestialSortOption(
    val sort: CelestialSort,
    val title: String,
    val description: String,
    val icon: ImageVector
)

private val celestialSortOptions = listOf(
    CelestialSortOption(CelestialSort.DEFAULT, "Default Order", "Standard planetary system hierarchy", Icons.Default.Public),
    CelestialSortOption(CelestialSort.NAME_ASC, "Name (A to Z)", "Alphabetical order from A to Z", Icons.Default.Language),
    CelestialSortOption(CelestialSort.NAME_DESC, "Name (Z to A)", "Alphabetical order from Z to A", Icons.Default.Language),
    CelestialSortOption(CelestialSort.RADIUS_DESC, "Size (Largest first)", "Ranked by physical radius in km", Icons.Default.Adjust),
    CelestialSortOption(CelestialSort.DISTANCE_ASC, "Distance (Closest first)", "Ranked by distance from Sun or Earth", Icons.Default.Explore),
    CelestialSortOption(CelestialSort.ORBIT_ASC, "Orbit Period (Shortest first)", "Ranked by orbital duration in days", Icons.Default.Star)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SolarSystemScreen(
    repository: SolarSystemRepository,
    onSettingsClick: () -> Unit = {},
    onBodyClick: (String) -> Unit = {}
) {
    val viewModel: SolarSystemViewModel = viewModel(factory = SolarSystemViewModel.Factory(repository))
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showFilterSheet by remember { mutableStateOf(false) }
    var sheetSelectedTab by remember { mutableIntStateOf(0) }

    val searchQuery = when (val state = uiState) {
        is SolarSystemUiState.Success -> state.searchQuery
        else -> ""
    }
    var searchInput by rememberSaveable { mutableStateOf(searchQuery) }
    LaunchedEffect(searchQuery) {
        if (searchQuery.isEmpty() && searchInput.isNotEmpty()) {
            searchInput = ""
        }
    }
    val selectedFilter = when (val state = uiState) {
        is SolarSystemUiState.Success -> state.selectedFilter
        else -> "All"
    }
    val selectedSort = when (val state = uiState) {
        is SolarSystemUiState.Success -> state.selectedSort
        else -> CelestialSort.DEFAULT
    }
    val hasActiveFilters = !selectedFilter.equals("All", ignoreCase = true) || selectedSort != CelestialSort.DEFAULT
    val configuration = LocalConfiguration.current
    val isTablet = configuration.smallestScreenWidthDp >= 600

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Solar System",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(onClick = onSettingsClick) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues)
                .imePadding()
        ) {
            AsteriaSearchBar(
                value = searchInput,
                onValueChange = {
                    searchInput = it
                    viewModel.onSearchQueryChanged(it)
                },
                placeholder = "Search celestial objects...",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                trailingContent = {
                    IconButton(onClick = {
                        sheetSelectedTab = 0
                        showFilterSheet = true
                    }) {
                        if (hasActiveFilters) {
                            BadgedBox(
                                badge = {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FilterList,
                                    contentDescription = "Filter and Sort",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = "Filter and Sort"
                            )
                        }
                    }
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val countText = when (val state = uiState) {
                    is SolarSystemUiState.Success -> "${state.bodies.size} celestial objects"
                    else -> ""
                }
                if (countText.isNotEmpty()) {
                    Text(
                        text = countText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!selectedFilter.equals("All", ignoreCase = true)) {
                        val activeLabel = celestialFilterOptions.find { it.id.equals(selectedFilter, ignoreCase = true) }?.title ?: selectedFilter
                        InputChip(
                            selected = true,
                            onClick = {
                                sheetSelectedTab = 0
                                showFilterSheet = true
                            },
                            label = {
                                Text(
                                    text = activeLabel,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear filter",
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { viewModel.onFilterSelected("All") }
                                )
                            },
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                    if (selectedSort != CelestialSort.DEFAULT) {
                        InputChip(
                            selected = true,
                            onClick = {
                                sheetSelectedTab = 1
                                showFilterSheet = true
                            },
                            label = {
                                Text(
                                    text = selectedSort.displayName,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear sort",
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { viewModel.onSortSelected(CelestialSort.DEFAULT) }
                                )
                            },
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }

            when (val state = uiState) {
                is SolarSystemUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                is SolarSystemUiState.Error -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.error
                            )
                            OutlinedButton(onClick = { viewModel.loadBodies() }) {
                                Text("Retry")
                            }
                        }
                    }
                }
                is SolarSystemUiState.Success -> {
                    if (state.bodies.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Text(
                                    text = if (state.searchQuery.isNotBlank()) "No celestial objects matching \"${state.searchQuery}\"" else "No celestial objects found in category \"${state.selectedFilter}\"",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(onClick = {
                                    viewModel.onSearchQueryChanged("")
                                    viewModel.onFilterSelected("All")
                                    viewModel.onSortSelected(CelestialSort.DEFAULT)
                                }) {
                                    Text("Reset Filters")
                                }
                            }
                        }
                    } else {
                        PullToRefreshBox(
                            isRefreshing = state.isRefreshing,
                            onRefresh = { viewModel.refresh() },
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (isTablet) {
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(minSize = 340.dp),
                                    contentPadding = PaddingValues(16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(state.bodies, key = { it.id }) { body ->
                                        CelestialBodyCard(
                                            body = body,
                                            onClick = { onBodyClick(body.id) }
                                        )
                                    }
                                }
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(state.bodies, key = { it.id }) { body ->
                                        CelestialBodyCard(
                                            body = body,
                                            onClick = { onBodyClick(body.id) }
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

    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentWidth(Alignment.CenterHorizontally)
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Explore & Filter",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (hasActiveFilters) {
                        TextButton(
                            onClick = {
                                viewModel.onFilterSelected("All")
                                viewModel.onSortSelected(CelestialSort.DEFAULT)
                                showFilterSheet = false
                            }
                        ) {
                            Text("Reset All")
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            onClick = { sheetSelectedTab = 0 },
                            shape = RoundedCornerShape(16.dp),
                            color = if (sheetSelectedTab == 0) MaterialTheme.colorScheme.primary else Color.Transparent,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FilterList,
                                    contentDescription = null,
                                    tint = if (sheetSelectedTab == 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Categories",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (sheetSelectedTab == 0) FontWeight.Bold else FontWeight.Medium,
                                    color = if (sheetSelectedTab == 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            onClick = { sheetSelectedTab = 1 },
                            shape = RoundedCornerShape(16.dp),
                            color = if (sheetSelectedTab == 1) MaterialTheme.colorScheme.primary else Color.Transparent,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Sort,
                                    contentDescription = null,
                                    tint = if (sheetSelectedTab == 1) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Sort",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (sheetSelectedTab == 1) FontWeight.Bold else FontWeight.Medium,
                                    color = if (sheetSelectedTab == 1) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                if (sheetSelectedTab == 0) {
                    celestialFilterOptions.forEach { option ->
                        val isSelected = selectedFilter.equals(option.id, ignoreCase = true)
                        Surface(
                            onClick = {
                                viewModel.onFilterSelected(option.id)
                                showFilterSheet = false
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = option.icon,
                                            contentDescription = option.title,
                                            tint = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = option.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = option.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                RadioButton(
                                    selected = isSelected,
                                    onClick = null
                                )
                            }
                        }
                    }
                } else {
                    celestialSortOptions.forEach { sortOption ->
                        val isSelected = selectedSort == sortOption.sort
                        Surface(
                            onClick = {
                                viewModel.onSortSelected(sortOption.sort)
                                showFilterSheet = false
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = sortOption.icon,
                                            contentDescription = sortOption.title,
                                            tint = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sortOption.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = sortOption.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                RadioButton(
                                    selected = isSelected,
                                    onClick = null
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
fun CelestialBodyCard(
    body: CelestialBodyEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale = animateFloatAsState(targetValue = if (isPressed) 0.98f else 1f, label = "card_scale")

    Card(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val s = scale.value
                scaleX = s
                scaleY = s
            }
            .semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.size(68.dp)
                ) {
                    CelestialBodyVisual(
                        body = body,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = body.englishName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (body.name.isNotBlank() && !body.name.equals(body.englishName, ignoreCase = true)) {
                                Text(
                                    text = body.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = when (body.bodyType.lowercase()) {
                                "planet" -> MaterialTheme.colorScheme.primaryContainer
                                "dwarf planet" -> MaterialTheme.colorScheme.secondaryContainer
                                "moon" -> MaterialTheme.colorScheme.tertiaryContainer
                                "star" -> MaterialTheme.colorScheme.errorContainer
                                "exoplanet" -> MaterialTheme.colorScheme.secondaryContainer
                                "deep sky", "deep sky object" -> MaterialTheme.colorScheme.tertiaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = body.bodyType,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = when (body.bodyType.lowercase()) {
                                    "planet" -> MaterialTheme.colorScheme.onPrimaryContainer
                                    "dwarf planet" -> MaterialTheme.colorScheme.onSecondaryContainer
                                    "moon" -> MaterialTheme.colorScheme.onTertiaryContainer
                                    "star" -> MaterialTheme.colorScheme.onErrorContainer
                                    "exoplanet" -> MaterialTheme.colorScheme.onSecondaryContainer
                                    "deep sky", "deep sky object" -> MaterialTheme.colorScheme.onTertiaryContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (body.bodyType.equals("Exoplanet", ignoreCase = true) && !body.aroundPlanetName.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        val hostText = if (body.constellation.isNotBlank()) "Host Star: ${body.aroundPlanetName} (${body.constellation})" else "Host Star: ${body.aroundPlanetName}"
                        Text(
                            text = hostText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (body.constellation.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Constellation: ${body.constellation}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (!body.aroundPlanetName.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Satellite of ${body.aroundPlanetName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (body.distanceLightYears > 0.0) {
                    val distStr = if (body.distanceLightYears >= 1000.0) "%,.0f ly".format(body.distanceLightYears) else "%.2f ly".format(body.distanceLightYears)
                    BodyStatItem(label = "Distance", value = distStr)
                } else if (body.meanRadius > 0.0 && body.meanRadius < 1e12) {
                    BodyStatItem(label = "Radius", value = "${formatNumber(body.meanRadius)} km")
                }
                if (body.spectralType.isNotBlank()) {
                    BodyStatItem(label = "Class", value = body.spectralType)
                } else if (body.gravity > 0.0) {
                    BodyStatItem(label = "Gravity", value = "${body.gravity} m/s²")
                }
                if (kotlin.math.abs(body.sideralOrbit) > 0.0) {
                    val absOrbit = kotlin.math.abs(body.sideralOrbit)
                    val orbitStr = if (absOrbit >= 365.25) {
                        "${"%.1f".format(absOrbit / 365.256)} yr"
                    } else {
                        "${"%.1f".format(absOrbit)} d"
                    }
                    BodyStatItem(label = "Orbit", value = orbitStr)
                } else if (body.avgTemp > 0.0) {
                    BodyStatItem(label = "Temp", value = "${body.avgTemp.toInt()} K")
                }
                if (body.moonCount > 0) {
                    val countLabel = when {
                        body.bodyType.equals("Star", ignoreCase = true) -> "Planets"
                        body.bodyType.equals("Deep Sky", ignoreCase = true) || body.bodyType.equals("Deep Sky Object", ignoreCase = true) -> "Members"
                        else -> "Moons"
                    }
                    BodyStatItem(label = countLabel, value = "${body.moonCount}")
                }
            }
        }
    }
}

@Composable
private fun BodyStatItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatNumber(value: Double): String {
    return if (value >= 1000.0) {
        "%,.0f".format(value)
    } else {
        "%.1f".format(value)
    }
}
