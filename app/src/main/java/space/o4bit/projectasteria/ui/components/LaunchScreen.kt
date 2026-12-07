package space.o4bit.projectasteria.ui.components

import space.o4bit.projectasteria.ui.theme.asteriaOutline
import space.o4bit.projectasteria.R
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.work.WorkManager
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.launch
import space.o4bit.projectasteria.AsteriaApplication
import space.o4bit.projectasteria.data.local.LaunchEntity
import space.o4bit.projectasteria.data.model.LaunchSortBy
import space.o4bit.projectasteria.data.model.SortDirection
import space.o4bit.projectasteria.data.repository.LaunchRepository
import space.o4bit.projectasteria.data.worker.LaunchReminderScheduler
import space.o4bit.projectasteria.ui.viewmodels.LaunchUiState
import space.o4bit.projectasteria.ui.viewmodels.LaunchViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private enum class LaunchQuickFilter(val label: String) {
    ALL("All"),
    GO("Go"),
    PINNED("Pinned"),
    REMINDERS("Reminders")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaunchScreen(
    launchRepository: LaunchRepository? = null,
    onSettingsClick: () -> Unit = {},
    onLaunchClick: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val application = context.applicationContext as AsteriaApplication
    val reminderScheduler = remember(context) { LaunchReminderScheduler(WorkManager.getInstance(context)) }
    val repository = remember(launchRepository, application, reminderScheduler) {
        launchRepository ?: LaunchRepository(
            launchDao = application.database.launchDao(),
            sortingPreferences = application.sortingPreferences,
            reminderScheduler = reminderScheduler,
            reminderPreferences = application.reminderPreferences,
            backgroundPreferences = application.backgroundPreferences
        )
    }
    val viewModel: LaunchViewModel = viewModel(
        factory = LaunchViewModel.Factory(repository, application.backgroundPreferences)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val sortBy by viewModel.sortBy.collectAsStateWithLifecycle()
    val sortDirection by viewModel.sortDirection.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val refreshError by viewModel.refreshError.collectAsStateWithLifecycle()

    val remindedIds by application.reminderPreferences.remindedLaunchIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val pinnedIds by application.backgroundPreferences.pinnedLaunchIds.collectAsStateWithLifecycle(initialValue = emptySet())

    var selectedFilter by rememberSaveable { mutableStateOf(LaunchQuickFilter.ALL) }
    var showSortSheet by remember { mutableStateOf(false) }
    var showPinnedSheet by remember { mutableStateOf(false) }
    var previewImageLaunch by remember { mutableStateOf<LaunchEntity?>(null) }

    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val listState = rememberSaveable(sortBy, sortDirection, selectedFilter, saver = LazyListState.Saver) {
        LazyListState(0, 0)
    }
    val gridState = rememberLazyGridState()
    val snackbarHostState = remember { SnackbarHostState() }
    val isTablet = LocalConfiguration.current.smallestScreenWidthDp >= 600
    val isAtTop by remember(isTablet, gridState, listState) {
        derivedStateOf { if (isTablet) !gridState.canScrollBackward else !listState.canScrollBackward }
    }
    val chromeState = rememberCollapsibleChromeState(isAtTop = { isAtTop })

    LaunchedEffect(Unit) {
        viewModel.refreshIfNeeded()
    }

    LaunchedEffect(refreshError) {
        refreshError?.let {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(it)
        }
    }

    val previewTarget = previewImageLaunch
    val previewImageUrl = previewTarget?.image?.trim()?.takeIf {
        it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
    }
    if (previewTarget != null && previewImageUrl != null) {
        FullscreenImageDialog(
            imageUrl = previewImageUrl,
            title = previewTarget.name,
            subtitle = previewTarget.providerName?.takeIf { it.isNotBlank() },
            onDismiss = { previewImageLaunch = null }
        )
    }

    val pinnedCount = remember(uiState, pinnedIds) {
        (uiState as? LaunchUiState.Success)?.launches?.count { pinnedIds.contains(it.id) } ?: pinnedIds.size
    }
    val reminderCount = remember(uiState, remindedIds) {
        (uiState as? LaunchUiState.Success)?.launches?.count { remindedIds.contains(it.id) } ?: remindedIds.size
    }

    val filteredLaunches = remember(uiState, selectedFilter, pinnedIds, remindedIds) {
        val all = (uiState as? LaunchUiState.Success)?.launches.orEmpty()
        when (selectedFilter) {
            LaunchQuickFilter.ALL -> all
            LaunchQuickFilter.GO -> all.filter {
                it.statusName.contains("Go", ignoreCase = true) ||
                    it.statusName.contains("In Flight", ignoreCase = true) ||
                    it.statusName.contains("Success", ignoreCase = true)
            }
            LaunchQuickFilter.PINNED -> all.filter { pinnedIds.contains(it.id) }
            LaunchQuickFilter.REMINDERS -> all.filter { remindedIds.contains(it.id) }
        }
    }

    val showHeroCard = selectedFilter == LaunchQuickFilter.ALL &&
        sortBy == LaunchSortBy.DATE &&
        sortDirection == SortDirection.ASCENDING

    val togglePin: (LaunchEntity) -> Unit = { launch ->
        val isPinned = pinnedIds.contains(launch.id)
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            application.backgroundPreferences.togglePinLaunch(launch.id)
            space.o4bit.projectasteria.widget.LaunchAppWidgetProvider.updateAllWidgets(context)
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                if (isPinned) "Unpinned from Widget" else "Pinned ${launch.name} to Widget"
            )
        }
    }

    val toggleReminder: (LaunchEntity) -> Unit = { launch ->
        val isReminded = remindedIds.contains(launch.id)
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            if (isReminded) {
                application.reminderPreferences.removeReminder(launch.id)
                reminderScheduler.cancel(launch.id)
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar("Reminder cancelled for ${launch.name}")
            } else {
                val scheduled = reminderScheduler.schedule(launch)
                if (scheduled) {
                    application.reminderPreferences.setReminder(launch.id)
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar("Reminder set 15m before ${launch.name}")
                } else {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar("Cannot set reminder for past or unknown launch time")
                }
            }
        }
    }

    AsteriaFloatingChromeScaffold(
        freezeTopPadding = !chromeState.visible,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = LocalFloatingNavBarHeight.current)
            )
        },
        topBar = { backdrop ->
            AsteriaHeader(
                title = { AsteriaTopBarTitle(text = stringResource(R.string.ui_tab_launches)) },
                backdrop = backdrop,
                actions = {
                    IconButton(onClick = { showPinnedSheet = true }) {
                        if (pinnedIds.isNotEmpty()) {
                            BadgedBox(
                                badge = {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ) {
                                        Text("${pinnedIds.size}")
                                    }
                                }
                            ) {
                                Icon(Icons.Default.PushPin, contentDescription = "Pinned Widget Launches")
                            }
                        } else {
                            Icon(Icons.Default.PushPin, contentDescription = "Pinned Widget Launches")
                        }
                    }
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh launches")
                    }
                    AsteriaSettingsIconButton(onClick = onSettingsClick)
                }
            )
        },
        floatingControls = {
            AnimatedVisibility(
                visible = chromeState.visible,
                enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
            ) {
                LaunchFilterAndSortStrip(
                    selectedFilter = selectedFilter,
                    pinnedCount = pinnedCount,
                    reminderCount = reminderCount,
                    sortLabel = stringResource(sortBy.labelRes),
                    sortDirection = sortDirection,
                    onSelectFilter = { selectedFilter = it },
                    onOpenSortSheet = { showSortSheet = true },
                    onToggleDirection = { viewModel.toggleDirection() }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(chromeState.nestedScrollConnection)
        ) {
            val contentStateKey = when (uiState) {
                is LaunchUiState.Loading -> "loading"
                is LaunchUiState.Error -> "error"
                is LaunchUiState.Success -> if (filteredLaunches.isEmpty()) "empty" else "content"
            }

            AnimatedContent(
                targetState = uiState,
                contentKey = { contentStateKey },
                transitionSpec = {
                    fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(160))
                },
                label = "launch_screen_state"
            ) { state ->
                when (state) {
                    is LaunchUiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                            contentAlignment = Alignment.Center
                        ) {
                            AsteriaLoadingIndicator(
                                label = "Loading launch manifest..."
                            )
                        }
                    }
                    is LaunchUiState.Error -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RocketLaunch,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Button(onClick = { viewModel.refresh() }) {
                                    Text("Retry")
                                }
                            }
                        }
                    }
                    is LaunchUiState.Success -> {
                        if (filteredLaunches.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.RocketLaunch,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Text(
                                        text = if (selectedFilter == LaunchQuickFilter.ALL) {
                                            "No upcoming launches found."
                                        } else {
                                            "No ${selectedFilter.label.lowercase()} launches right now."
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (selectedFilter != LaunchQuickFilter.ALL) {
                                        FilledTonalButton(onClick = { selectedFilter = LaunchQuickFilter.ALL }) {
                                            Text("Show All Launches")
                                        }
                                    }
                                }
                            }
                        } else {
                            AsteriaPullToRefreshBox(
                                isRefreshing = isRefreshing,
                                onRefresh = { viewModel.refresh() },
                                indicatorPaddingTop = innerPadding.calculateTopPadding(),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                if (isTablet) {
                                    LazyVerticalGrid(
                                        state = gridState,
                                        columns = GridCells.Adaptive(minSize = 360.dp),
                                        contentPadding = PaddingValues(
                                            start = 16.dp,
                                            end = 16.dp,
                                            top = innerPadding.calculateTopPadding() + 8.dp,
                                            bottom = innerPadding.calculateBottomPadding() + 16.dp
                                        ),
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(14.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        itemsIndexed(
                                            items = filteredLaunches,
                                            key = { _, launch -> "${sortBy.name}_${sortDirection.name}_${launch.id}" },
                                            contentType = { index, _ -> if (showHeroCard && index == 0) "hero_launch" else "mission_launch" },
                                            span = { index, _ ->
                                                if (showHeroCard && index == 0) GridItemSpan(2) else GridItemSpan(1)
                                            }
                                        ) { index, launch ->
                                            val isReminded = remindedIds.contains(launch.id)
                                            val isPinned = pinnedIds.contains(launch.id)
                                            if (showHeroCard && index == 0) {
                                                HeroLaunchCard(
                                                    launch = launch,
                                                    isReminded = isReminded,
                                                    isPinned = isPinned,
                                                    onClick = { onLaunchClick(launch.id) },
                                                    onImageClick = { previewImageLaunch = launch },
                                                    onTogglePin = { togglePin(launch) },
                                                    onToggleReminder = { toggleReminder(launch) },
                                                    modifier = Modifier.animateItem()
                                                )
                                            } else {
                                                MissionLaunchCard(
                                                    launch = launch,
                                                    isReminded = isReminded,
                                                    isPinned = isPinned,
                                                    onClick = { onLaunchClick(launch.id) },
                                                    onImageClick = { previewImageLaunch = launch },
                                                    onTogglePin = { togglePin(launch) },
                                                    onToggleReminder = { toggleReminder(launch) },
                                                    modifier = Modifier.animateItem()
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    LazyColumn(
                                        state = listState,
                                        contentPadding = PaddingValues(
                                            start = 16.dp,
                                            end = 16.dp,
                                            top = innerPadding.calculateTopPadding() + 8.dp,
                                            bottom = innerPadding.calculateBottomPadding() + 16.dp
                                        ),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        itemsIndexed(
                                            items = filteredLaunches,
                                            key = { _, launch -> "${sortBy.name}_${sortDirection.name}_${launch.id}" },
                                            contentType = { index, _ -> if (showHeroCard && index == 0) "hero_launch" else "mission_launch" }
                                        ) { index, launch ->
                                            val isReminded = remindedIds.contains(launch.id)
                                            val isPinned = pinnedIds.contains(launch.id)
                                            if (showHeroCard && index == 0) {
                                                HeroLaunchCard(
                                                    launch = launch,
                                                    isReminded = isReminded,
                                                    isPinned = isPinned,
                                                    onClick = { onLaunchClick(launch.id) },
                                                    onImageClick = { previewImageLaunch = launch },
                                                    onTogglePin = { togglePin(launch) },
                                                    onToggleReminder = { toggleReminder(launch) },
                                                    modifier = Modifier.animateItem()
                                                )
                                            } else {
                                                MissionLaunchCard(
                                                    launch = launch,
                                                    isReminded = isReminded,
                                                    isPinned = isPinned,
                                                    onClick = { onLaunchClick(launch.id) },
                                                    onImageClick = { previewImageLaunch = launch },
                                                    onTogglePin = { togglePin(launch) },
                                                    onToggleReminder = { toggleReminder(launch) },
                                                    modifier = Modifier.animateItem()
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

        if (showSortSheet) {
            SortOptionBottomSheet(
                options = LaunchSortBy.entries,
                selectedOption = sortBy,
                getOptionLabel = { stringResource(it.labelRes) },
                getOptionIcon = { option ->
                    when (option) {
                        LaunchSortBy.DATE -> Icons.Default.Schedule
                        LaunchSortBy.NAME -> Icons.AutoMirrored.Filled.Sort
                    }
                },
                onOptionSelected = { newSort ->
                    viewModel.setSortBy(newSort)
                    showSortSheet = false
                },
                onDismissRequest = { showSortSheet = false }
            )
        }
        if (showPinnedSheet) {
            PinnedLaunchesSheet(
                onDismissRequest = { showPinnedSheet = false },
                onLaunchClick = onLaunchClick
            )
        }
    }
}

@Composable
private fun LaunchFilterAndSortStrip(
    selectedFilter: LaunchQuickFilter,
    pinnedCount: Int,
    reminderCount: Int,
    sortLabel: String,
    sortDirection: SortDirection,
    onSelectFilter: (LaunchQuickFilter) -> Unit,
    onOpenSortSheet: () -> Unit,
    onToggleDirection: () -> Unit
) {
    val hazeState = LocalScreenHazeState.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LazyRow(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(end = 8.dp, top = 2.dp, bottom = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(LaunchQuickFilter.entries, key = { it.name }) { filter ->
                val count = when (filter) {
                    LaunchQuickFilter.PINNED -> pinnedCount
                    LaunchQuickFilter.REMINDERS -> reminderCount
                    else -> 0
                }
                AsteriaFilterChip(
                    selected = selectedFilter == filter,
                    onClick = { onSelectFilter(filter) },
                    label = if (count > 0) "${filter.label} ($count)" else filter.label
                )
            }
        }
        Surface(
            modifier = Modifier
                .size(36.dp)
                .then(
                    if (hazeState != null) {
                        Modifier.asteriaFloatingGlass(
                            hazeState = hazeState,
                            shape = CircleShape,
                            shadowElevation = 4.dp
                        )
                    } else {
                        Modifier
                    }
                ),
            shape = CircleShape,
            color = if (hazeState != null) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
            border = if (hazeState != null) null else asteriaOutline(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
        ) {
            IconButton(
                onClick = onOpenSortSheet,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Sort,
                    contentDescription = stringResource(R.string.ui_sort_selection, sortLabel),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(6.dp))
        AsteriaSortDirectionButton(
            isAscending = sortDirection == SortDirection.ASCENDING,
            onClick = onToggleDirection
        )
    }
}

@Composable
private fun HeroLaunchCard(
    launch: LaunchEntity,
    isReminded: Boolean,
    isPinned: Boolean,
    onClick: () -> Unit,
    onImageClick: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleReminder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "hero_launch_press"
    )
    val (vehicleName, missionTitle) = remember(launch.name) { splitLaunchName(launch.name) }
    val formattedDate = remember(launch.net) { formatLaunchShortDate(launch.net) }
    val (statusColor, isPulsing) = launchStatusAppearance(launch.statusName, MaterialTheme.colorScheme.primary)
    val validImageUrl = rememberValidImageUrl(launch.image)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(24.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            ),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.84f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = asteriaOutline(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        shadowElevation = 6.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, top = 12.dp, end = 12.dp)
                    .height(210.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .then(if (validImageUrl != null) Modifier.clickable(onClick = onImageClick) else Modifier)
            ) {
                LaunchThumbnailMedia(
                    imageUrl = validImageUrl,
                    contentDescription = launch.name,
                    iconSize = 48.dp,
                    modifier = Modifier.fillMaxSize()
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.28f),
                                0.45f to Color.Transparent,
                                0.79f to Color.Black.copy(alpha = 0.74f),
                                1f to Color.Black.copy(alpha = 0.88f)
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                        border = BorderStroke(0.8.dp, statusColor.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PulsingBeaconDot(
                                color = statusColor,
                                size = 7.dp,
                                pulsing = isPulsing
                            )
                            Text(
                                text = launch.statusName.ifBlank { "Scheduled" },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (validImageUrl != null) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.82f),
                            border = asteriaOutline(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), 0.8.dp),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Fullscreen,
                                    contentDescription = "Expand rocket image",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val eyebrowText = listOfNotNull(
                        "NEXT UP",
                        launch.providerName?.takeIf { it.isNotBlank() },
                        vehicleName
                    ).distinct().joinToString(" • ")
                    Text(
                        text = eyebrowText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.94f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = missionTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CosmicCountdownTicker(
                    netMillis = launch.netMillis,
                    statusName = launch.statusName,
                    compact = false
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val locationLine = listOfNotNull(
                        launch.padName?.takeIf { it.isNotBlank() },
                        launch.locationName?.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")
                    if (locationLine.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Place,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = locationLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StarburstIconButton(
                            isActive = isPinned,
                            activeIcon = Icons.Filled.PushPin,
                            inactiveIcon = Icons.Outlined.PushPin,
                            activeTint = MaterialTheme.colorScheme.onPrimaryContainer,
                            inactiveTint = MaterialTheme.colorScheme.onSurfaceVariant,
                            activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentDescription = if (isPinned) "Unpin from Home" else "Pin to Home",
                            onClick = onTogglePin
                        )
                        StarburstIconButton(
                            isActive = isReminded,
                            activeIcon = Icons.Filled.Notifications,
                            inactiveIcon = Icons.Default.NotificationsOff,
                            activeTint = MaterialTheme.colorScheme.onTertiaryContainer,
                            inactiveTint = MaterialTheme.colorScheme.onSurfaceVariant,
                            activeContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentDescription = if (isReminded) "Cancel reminder" else "Set reminder",
                            onClick = onToggleReminder
                        )
                    }
                    FilledTonalButton(
                        onClick = onClick,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Mission Details",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MissionLaunchCard(
    launch: LaunchEntity,
    isReminded: Boolean,
    isPinned: Boolean,
    onClick: () -> Unit,
    onImageClick: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleReminder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "mission_launch_press"
    )
    val (vehicleName, missionTitle) = remember(launch.name) { splitLaunchName(launch.name) }
    val formattedDate = remember(launch.net) { formatLaunchShortDate(launch.net) }
    val (statusColor, isPulsing) = launchStatusAppearance(launch.statusName, MaterialTheme.colorScheme.primary)
    val validImageUrl = rememberValidImageUrl(launch.image)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            ),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
        border = asteriaOutline(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            LaunchThumbnailMedia(
                imageUrl = validImageUrl,
                contentDescription = launch.name,
                iconSize = 28.dp,
                modifier = Modifier
                    .width(92.dp)
                    .height(108.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .then(if (validImageUrl != null) Modifier.clickable(onClick = onImageClick) else Modifier)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        PulsingBeaconDot(
                            color = statusColor,
                            size = 6.dp,
                            pulsing = isPulsing
                        )
                        val headerText = listOfNotNull(
                            compactStatusLabel(launch.statusName),
                            launch.providerName?.takeIf { it.isNotBlank() }
                        ).joinToString(" • ")
                        Text(
                            text = headerText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    CosmicCountdownTicker(
                        netMillis = launch.netMillis,
                        statusName = launch.statusName,
                        compact = true
                    )
                }

                if (!vehicleName.isNullOrBlank()) {
                    Text(
                        text = vehicleName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = missionTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!launch.locationName.isNullOrBlank()) {
                            Text(
                                text = launch.locationName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StarburstIconButton(
                            isActive = isPinned,
                            activeIcon = Icons.Filled.PushPin,
                            inactiveIcon = Icons.Outlined.PushPin,
                            activeTint = MaterialTheme.colorScheme.onPrimaryContainer,
                            inactiveTint = MaterialTheme.colorScheme.onSurfaceVariant,
                            activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentDescription = if (isPinned) "Unpin from Home" else "Pin to Home",
                            onClick = onTogglePin,
                            buttonSize = 34.dp,
                            iconSize = 18.dp
                        )
                        StarburstIconButton(
                            isActive = isReminded,
                            activeIcon = Icons.Filled.Notifications,
                            inactiveIcon = Icons.Default.NotificationsOff,
                            activeTint = MaterialTheme.colorScheme.onTertiaryContainer,
                            inactiveTint = MaterialTheme.colorScheme.onSurfaceVariant,
                            activeContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentDescription = if (isReminded) "Cancel reminder" else "Set reminder",
                            onClick = onToggleReminder,
                            buttonSize = 34.dp,
                            iconSize = 18.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberValidImageUrl(imageUrl: String?): String? = remember(imageUrl) {
    imageUrl?.trim()?.takeIf {
        it.startsWith("https://", ignoreCase = true) ||
            it.startsWith("http://", ignoreCase = true)
    }
}

@Composable
private fun LaunchThumbnailMedia(
    imageUrl: String?,
    contentDescription: String,
    iconSize: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var loadFailed by remember(imageUrl) { mutableStateOf(false) }

    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                listOf(
                    Color(0xFF0F172A),
                    Color(0xFF1E293B),
                    Color(0xFF312E81)
                )
            )
        ),
        contentAlignment = Alignment.Center
    ) {
        if (imageUrl != null && !loadFailed) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                onError = { loadFailed = true },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Default.RocketLaunch,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

private fun splitLaunchName(rawName: String): Pair<String?, String> {
    val parts = rawName.split(" | ", limit = 2)
    return if (parts.size == 2) {
        parts[0].trim().takeIf { it.isNotEmpty() } to parts[1].trim().ifEmpty { rawName }
    } else {
        null to rawName
    }
}

private fun compactStatusLabel(statusName: String): String = when {
    statusName.contains("In Flight", ignoreCase = true) -> "In Flight"
    statusName.contains("Go for Launch", ignoreCase = true) -> "Go"
    statusName.contains("Launch Successful", ignoreCase = true) -> "Success"
    statusName.contains("TBC", ignoreCase = true) || statusName.contains("To Be Confirmed", ignoreCase = true) -> "TBC"
    statusName.contains("TBD", ignoreCase = true) || statusName.contains("To Be Determined", ignoreCase = true) -> "TBD"
    statusName.contains("Hold", ignoreCase = true) -> "Hold"
    statusName.contains("Failure", ignoreCase = true) -> "Failed"
    else -> statusName.ifBlank { "Scheduled" }
}

private fun launchStatusAppearance(statusName: String, fallbackColor: Color): Pair<Color, Boolean> = when {
    statusName.contains("In Flight", ignoreCase = true) -> Color(0xFF38BDF8) to true
    statusName.contains("Go", ignoreCase = true) -> Color(0xFF10B981) to true
    statusName.contains("Success", ignoreCase = true) -> Color(0xFF10B981) to false
    statusName.contains("TBC", ignoreCase = true) ||
        statusName.contains("To Be Confirmed", ignoreCase = true) -> Color(0xFFF59E0B) to true
    statusName.contains("TBD", ignoreCase = true) ||
        statusName.contains("To Be Determined", ignoreCase = true) -> Color(0xFFF59E0B) to false
    statusName.contains("Hold", ignoreCase = true) ||
        statusName.contains("Failure", ignoreCase = true) -> Color(0xFFEF4444) to false
    else -> fallbackColor to false
}

private fun formatLaunchShortDate(rawNet: String): String {
    val parsed = LaunchRepository.parseLaunchInstant(rawNet)
    return if (parsed != null) {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .withZone(ZoneId.systemDefault())
            .format(parsed)
    } else {
        rawNet
    }
}
