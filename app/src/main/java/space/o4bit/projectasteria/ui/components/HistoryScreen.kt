package space.o4bit.projectasteria.ui.components
import space.o4bit.projectasteria.R
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.ui.window.Dialog
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import coil.compose.AsyncImage
import coil.request.ImageRequest
import space.o4bit.projectasteria.data.model.EnhancedAstronomyPicture
import space.o4bit.projectasteria.data.repository.SpaceRepository
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    repository: SpaceRepository,
    initialShowFavorites: Boolean = false,
    onNavigateUp: () -> Unit,
    onApodClick: (EnhancedAstronomyPicture) -> Unit
) {
    val pagingDataFlow = remember { repository.getApodHistory() }
    val lazyPagingItems = pagingDataFlow.collectAsLazyPagingItems()
    var searchQuery by remember { mutableStateOf("") }
    var showFavoritesOnly by remember { mutableStateOf(initialShowFavorites) }
    val activeResults by remember(searchQuery, showFavoritesOnly) {
        val trimmed = searchQuery.trim()
        when {
            showFavoritesOnly && trimmed.isNotBlank() -> repository.searchFavoriteApods(trimmed)
            showFavoritesOnly -> repository.getFavoriteApods()
            trimmed.isNotBlank() -> repository.searchApods(trimmed)
            else -> kotlinx.coroutines.flow.flowOf(emptyList())
        }
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    val apodLaunchDate = remember { LocalDate.of(1995, 6, 16) }
    val today = remember { LocalDate.now() }
    val minEpochMillis = remember(apodLaunchDate) {
        apodLaunchDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val maxEpochMillis = remember(today) {
        today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }

    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var isLoadingDate by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = maxEpochMillis,
        yearRange = 1995..today.year,
        selectableDates = remember(minEpochMillis, maxEpochMillis, today) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis in minEpochMillis..maxEpochMillis
                }
                override fun isSelectableYear(year: Int): Boolean {
                    return year in 1995..today.year
                }
            }
        }
    )

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selectedMillis = datePickerState.selectedDateMillis
                        showDatePicker = false
                        if (selectedMillis != null) {
                            val selectedDate = Instant.ofEpochMilli(selectedMillis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            val formattedDate = DateTimeFormatter.ISO_LOCAL_DATE.format(selectedDate)
                            scope.launch {
                                isLoadingDate = true
                                try {
                                    val apod = repository.getApodByDate(formattedDate)
                                    if (apod != null) {
                                        onApodClick(apod)
                                    } else {
                                        snackbarHostState.showSnackbar("Unable to load APOD for $formattedDate")
                                    }
                                } finally {
                                    isLoadingDate = false
                                }
                            }
                        }
                    },
                    enabled = datePickerState.selectedDateMillis != null
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (isLoadingDate) {
        Dialog(onDismissRequest = {}) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Row(
                    modifier = Modifier.padding(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    AsteriaLoadingIndicator(size = 36.dp, contained = false)
                    Text(
                        text = "Loading APOD...",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
    }

    val favoritesListState = rememberLazyListState()
    val searchListState = rememberLazyListState()
    val pagingListState = rememberLazyListState()
    val isAtTop by remember(showFavoritesOnly, searchQuery, favoritesListState, searchListState, pagingListState) {
        derivedStateOf {
            when {
                showFavoritesOnly -> !favoritesListState.canScrollBackward
                searchQuery.isNotBlank() -> !searchListState.canScrollBackward
                else -> !pagingListState.canScrollBackward
            }
        }
    }
    val chromeState = rememberCollapsibleChromeState(isAtTop = { isAtTop })

    AsteriaFloatingChromeScaffold(
        modifier = Modifier.imePadding(),
        freezeTopPadding = !chromeState.visible,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = { backdrop ->
            AsteriaHeader(
                title = { AsteriaTopBarTitle(stringResource(R.string.ui_previous_apods)) },
                backdrop = backdrop,
                navigationIcon = {
                    AsteriaBackButton(onClick = onNavigateUp)
                },
                actions = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = "Select APOD by date"
                        )
                    }
                    AsteriaFilterChip(
                        selected = showFavoritesOnly,
                        onClick = { showFavoritesOnly = !showFavoritesOnly },
                        label = "Favorites",
                        leadingIcon = if (showFavoritesOnly) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        leadingIconTint = if (showFavoritesOnly) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }
            )
        },
        floatingControls = {
            AnimatedVisibility(
                visible = chromeState.visible,
                enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentWidth(Alignment.CenterHorizontally)
                        .widthIn(max = 840.dp)
                ) {
                    AsteriaSearchBar(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "Search title, explanation, or date...",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            }
        }
    ) { innerPadding ->
        val listBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp
        val listTopPadding = innerPadding.calculateTopPadding() + 8.dp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .wrapContentWidth(Alignment.CenterHorizontally)
                .widthIn(max = 840.dp)
                .nestedScroll(chromeState.nestedScrollConnection)
        ) {
            if (showFavoritesOnly) {
                if (activeResults.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = listTopPadding, bottom = listBottomPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        if (searchQuery.isNotBlank()) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Text(
                                    text = "No favorite APODs matching \"$searchQuery\"",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                androidx.compose.material3.OutlinedButton(onClick = { searchQuery = "" }) {
                                    Text("Clear Search")
                                }
                            }
                        } else {
                            Text(
                                text = "No favorite APODs saved yet.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = favoritesListState,
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = listTopPadding, bottom = listBottomPadding),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (searchQuery.isNotBlank()) {
                            item(key = "fav_count") {
                                Text(
                                    text = "${activeResults.size} favorite APODs found",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        items(activeResults, key = { it.astronomyPicture.date }) { item ->
                            HistoryItemCard(
                                item = item,
                                onClick = { onApodClick(item) },
                                onToggleFavorite = {
                                    scope.launch {
                                        repository.setFavorite(item.astronomyPicture.date, !item.isFavorite)
                                    }
                                }
                            )
                        }
                    }
                }
            } else if (searchQuery.isNotBlank()) {
                if (activeResults.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = listTopPadding, bottom = listBottomPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                text = "No APODs matching \"$searchQuery\"",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            androidx.compose.material3.OutlinedButton(onClick = { searchQuery = "" }) {
                                Text("Clear Search")
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = searchListState,
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = listTopPadding, bottom = listBottomPadding),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item(key = "search_count") {
                            Text(
                                text = "${activeResults.size} APODs found",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(activeResults, key = { it.astronomyPicture.date }) { item ->
                            HistoryItemCard(
                                item = item,
                                onClick = { onApodClick(item) },
                                onToggleFavorite = {
                                    scope.launch {
                                        repository.setFavorite(item.astronomyPicture.date, !item.isFavorite)
                                    }
                                }
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = pagingListState,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = listTopPadding, bottom = listBottomPadding),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        count = lazyPagingItems.itemCount,
                        key = lazyPagingItems.itemKey { it.astronomyPicture.date },
                        contentType = lazyPagingItems.itemContentType { "ApodItem" }
                    ) { index ->
                        val item = lazyPagingItems[index]
                        if (item != null) {
                            HistoryItemCard(
                                item = item,
                                onClick = { onApodClick(item) },
                                onToggleFavorite = {
                                    scope.launch {
                                        repository.setFavorite(item.astronomyPicture.date, !item.isFavorite)
                                    }
                                }
                            )
                        }
                    }
                    lazyPagingItems.apply {
                        when {
                            loadState.refresh is LoadState.Loading -> {
                                item {
                                    Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                                        AsteriaLoadingIndicator()
                                    }
                                }
                            }
                            loadState.refresh is LoadState.Error -> {
                                val error = lazyPagingItems.loadState.refresh as LoadState.Error
                                item {
                                    Column(
                                        modifier = Modifier.fillParentMaxSize(),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(text = error.error.localizedMessage ?: "Unknown Error")
                                        TextButton(onClick = { retry() }) {
                                            Text("Retry")
                                        }
                                    }
                                }
                            }
                            loadState.append is LoadState.Loading -> {
                                item {
                                    Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                        AsteriaLoadingIndicator(size = 32.dp, contained = false)
                                    }
                                }
                            }
                            loadState.append is LoadState.Error -> {
                                val error = lazyPagingItems.loadState.append as LoadState.Error
                                item {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = error.error.localizedMessage ?: "Unknown Error",
                                            textAlign = TextAlign.Center
                                        )
                                        TextButton(onClick = { retry() }) {
                                            Text("Retry")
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
}
@Composable
fun HistoryItemCard(
    item: EnhancedAstronomyPicture,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (isPressed) 0.95f else 1f, label = "scale")
    Card(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .height(84.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                val imageUrl = if (item.astronomyPicture.mediaType == "video") {
                    item.astronomyPicture.thumbnail ?: space.o4bit.projectasteria.utils.VideoEmbedUtils.extractVideoThumbnailUrl(item.astronomyPicture.url ?: item.astronomyPicture.hdUrl)
                } else {
                    item.astronomyPicture.thumbnail ?: item.astronomyPicture.url
                }
                if (imageUrl != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(imageUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                androidx.compose.ui.graphics.Brush.linearGradient(
                                    listOf(
                                        Color(0xFF0F172A),
                                        Color(0xFF1E1B4B)
                                    )
                                )
                            )
                    )
                }
                if (item.astronomyPicture.mediaType == "video") {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.65f),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Video",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = item.astronomyPicture.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.astronomyPicture.date,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            androidx.compose.material3.IconButton(onClick = onToggleFavorite) {
                androidx.compose.material3.Icon(
                    imageVector = if (item.isFavorite) androidx.compose.material.icons.Icons.Filled.Favorite else androidx.compose.material.icons.Icons.Outlined.FavoriteBorder,
                    contentDescription = if (item.isFavorite) "Remove from favorites" else "Add to favorites",
                    tint = if (item.isFavorite) androidx.compose.material3.MaterialTheme.colorScheme.error else androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}