package space.o4bit.projectasteria.ui.components

import space.o4bit.projectasteria.ui.theme.asteriaOutline
import space.o4bit.projectasteria.R
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import space.o4bit.projectasteria.AsteriaApplication
import space.o4bit.projectasteria.analytics.AnalyticsEvents
import space.o4bit.projectasteria.analytics.AnalyticsParams
import space.o4bit.projectasteria.analytics.LocalAnalyticsTracker
import space.o4bit.projectasteria.data.local.NewsArticleEntity
import space.o4bit.projectasteria.data.repository.SpaceNewsRepository
import space.o4bit.projectasteria.data.worker.NewsSourceNotificationWorker
import space.o4bit.projectasteria.ui.viewmodels.SpaceNewsTab
import space.o4bit.projectasteria.ui.viewmodels.SpaceNewsUiState
import space.o4bit.projectasteria.ui.viewmodels.SpaceNewsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpaceNewsScreen(
    repository: SpaceNewsRepository,
    onBackClick: (() -> Unit)? = null,
    onSettingsClick: (() -> Unit)? = null,
    onRequestNotificationPermission: () -> Unit = {},
    onArticleClick: (String) -> Unit
) {
    val analytics = LocalAnalyticsTracker.current
    val viewModel = spaceNewsViewModel(repository)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showSourcesDialog by rememberSaveable { mutableStateOf(false) }
    var previewImageArticle by remember { mutableStateOf<NewsArticleEntity?>(null) }

    val previewTarget = previewImageArticle
    val previewImageUrl = previewTarget?.imageUrl?.takeIf { it.isNotBlank() }
    if (previewTarget != null && previewImageUrl != null) {
        FullscreenImageDialog(
            imageUrl = previewImageUrl,
            title = previewTarget.title,
            subtitle = previewTarget.newsSite.takeIf { it.isNotBlank() },
            onDismiss = { previewImageArticle = null }
        )
    }

    val configuration = LocalConfiguration.current
    val isTablet = configuration.smallestScreenWidthDp >= 600
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    val isAtTop by remember(isTablet, gridState, listState) {
        derivedStateOf { if (isTablet) !gridState.canScrollBackward else !listState.canScrollBackward }
    }
    val chromeState = rememberCollapsibleChromeState(isAtTop = { isAtTop })

    val shouldLoadMore by remember(
        uiState.articles.size,
        uiState.hasMore,
        uiState.isLoadingMore,
        uiState.isLoading,
        uiState.selectedTab,
        isTablet
    ) {
        derivedStateOf {
            if (uiState.selectedTab == SpaceNewsTab.SAVED || !uiState.hasMore || uiState.isLoading || uiState.isLoadingMore) {
                false
            } else if (isTablet) {
                val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                uiState.articles.isNotEmpty() && lastVisible >= uiState.articles.size - 4
            } else {
                val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                uiState.articles.isNotEmpty() && lastVisible >= uiState.articles.size - 4
            }
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) {
            viewModel.loadMore()
        }
    }

    val hasSourceModifiers = uiState.selectedSource != null ||
        uiState.excludedSources.isNotEmpty() ||
        uiState.notifiedSources.isNotEmpty()
    val showSourcesButton = uiState.availableSources.isNotEmpty() ||
        uiState.postsBySource.isNotEmpty() ||
        hasSourceModifiers

    AsteriaFloatingChromeScaffold(
        modifier = Modifier.imePadding(),
        freezeTopPadding = !chromeState.visible,
        topBar = { backdrop ->
            AsteriaHeader(
                title = {
                    AsteriaTopBarTitle(text = stringResource(R.string.ui_space_news))
                },
                backdrop = backdrop,
                navigationIcon = {
                    if (onBackClick != null) {
                        AsteriaBackButton(onClick = onBackClick)
                    }
                },
                actions = {
                    if (uiState.selectedTab != SpaceNewsTab.SAVED) {
                        IconButton(onClick = { viewModel.refresh() }) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh news"
                            )
                        }
                    }
                    if (onSettingsClick != null) {
                        AsteriaSettingsIconButton(onClick = onSettingsClick)
                    }
                }
            )
        },
        floatingControls = {
            AnimatedVisibility(
                visible = chromeState.visible,
                enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AsteriaSearchBar(
                        value = uiState.searchQuery,
                        onValueChange = { viewModel.updateSearchQuery(it) },
                        placeholder = "Search space news...",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        trailingContent = if (showSourcesButton) {
                            {
                                IconButton(onClick = { showSourcesDialog = true }) {
                                    if (hasSourceModifiers) {
                                        BadgedBox(
                                            badge = {
                                                Badge(
                                                    containerColor = MaterialTheme.colorScheme.primary,
                                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                                )
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.FilterList,
                                                contentDescription = "Manage news sources",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.FilterList,
                                            contentDescription = "Manage news sources"
                                        )
                                    }
                                }
                            }
                        } else null
                    )

                    AsteriaSegmentedBar(
                        options = SpaceNewsTab.entries.map { it.label },
                        selectedIndex = uiState.selectedTab.ordinal,
                        onSelect = { index ->
                            val tab = SpaceNewsTab.entries[index]
                            analytics.logEvent(
                                AnalyticsEvents.NEWS_CATEGORY_CHANGED,
                                mapOf(AnalyticsParams.CONTENT_TYPE to tab.name.lowercase())
                            )
                            viewModel.selectTab(tab)
                        },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )

                    if (hasSourceModifiers) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (uiState.selectedSource != null) {
                                item(key = "selected_source") {
                                    AsteriaFilterChip(
                                        selected = true,
                                        onClick = { showSourcesDialog = true },
                                        label = uiState.selectedSource ?: "",
                                        leadingIcon = Icons.Outlined.FilterList,
                                        trailingIcon = Icons.Default.Close,
                                        onTrailingIconClick = {
                                            analytics.logEvent(
                                                AnalyticsEvents.NEWS_SOURCE_FILTERED,
                                                mapOf(AnalyticsParams.NEWS_SITE to "all")
                                            )
                                            viewModel.selectSource(null)
                                        }
                                    )
                                }
                            }
                            if (uiState.excludedSources.isNotEmpty()) {
                                item(key = "hidden_sources") {
                                    AsteriaFilterChip(
                                        selected = false,
                                        onClick = { showSourcesDialog = true },
                                        label = "${uiState.excludedSources.size} hidden"
                                    )
                                }
                            }
                            if (uiState.notifiedSources.isNotEmpty()) {
                                item(key = "notified_sources") {
                                    AsteriaFilterChip(
                                        selected = true,
                                        onClick = { showSourcesDialog = true },
                                        label = "${uiState.notifiedSources.size} alert${if (uiState.notifiedSources.size == 1) "" else "s"}"
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (uiState.errorMessage != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = uiState.errorMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        FilledTonalButton(onClick = { viewModel.refresh() }) {
                            Text("Retry")
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        AsteriaPullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = { viewModel.refresh() },
            indicatorPaddingTop = innerPadding.calculateTopPadding(),
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(chromeState.nestedScrollConnection)
        ) {
            when {
                uiState.isLoading && uiState.articles.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        AsteriaLoadingIndicator(
                            label = "Receiving space dispatches..."
                        )
                    }
                }
                uiState.articles.isEmpty() -> {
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
                                imageVector = Icons.Outlined.Newspaper,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = if (uiState.selectedTab == SpaceNewsTab.SAVED) {
                                    "No saved articles yet"
                                } else {
                                    "No matching space news found"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (uiState.selectedTab != SpaceNewsTab.SAVED) {
                                FilledTonalButton(onClick = { viewModel.refresh() }) {
                                    Text("Refresh")
                                }
                            }
                        }
                    }
                }
                isTablet -> {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = innerPadding.calculateTopPadding() + 8.dp,
                            bottom = innerPadding.calculateBottomPadding() + 16.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        val showHero = uiState.searchQuery.isBlank() && uiState.selectedSource == null && uiState.selectedTab != SpaceNewsTab.SAVED
                        itemsIndexed(
                            items = uiState.articles,
                            key = { _, item -> item.cacheKey },
                            contentType = { index, _ -> if (showHero && index == 0) "hero" else "story" },
                            span = { index, _ ->
                                if (showHero && index == 0) GridItemSpan(2) else GridItemSpan(1)
                            }
                        ) { index, article ->
                            val onOpen = {
                                analytics.logEvent(
                                    AnalyticsEvents.NEWS_ARTICLE_OPENED,
                                    mapOf(
                                        AnalyticsParams.ARTICLE_ID to article.articleId.toString(),
                                        AnalyticsParams.CONTENT_TYPE to article.contentType,
                                        AnalyticsParams.NEWS_SITE to article.newsSite
                                    )
                                )
                                onArticleClick(article.cacheKey)
                            }
                            val onToggleBookmark = {
                                analytics.logEvent(
                                    AnalyticsEvents.NEWS_BOOKMARKED,
                                    mapOf(
                                        AnalyticsParams.ARTICLE_ID to article.articleId.toString(),
                                        AnalyticsParams.IS_BOOKMARKED to !article.isBookmarked
                                    )
                                )
                                viewModel.toggleBookmark(article)
                            }
                            if (showHero && index == 0) {
                                HeroNewsCard(
                                    article = article,
                                    onClick = onOpen,
                                    onImageClick = { previewImageArticle = article },
                                    onBookmarkToggle = onToggleBookmark
                                )
                            } else {
                                CompactNewsCard(
                                    article = article,
                                    onClick = onOpen,
                                    onImageClick = { previewImageArticle = article },
                                    onBookmarkToggle = onToggleBookmark
                                )
                            }
                        }
                        if (uiState.isLoadingMore || (uiState.hasMore && uiState.selectedTab != SpaceNewsTab.SAVED)) {
                            item(
                                key = "pagination_footer",
                                contentType = "footer",
                                span = { GridItemSpan(2) }
                            ) {
                                NewsPaginationFooter(
                                    isLoadingMore = uiState.isLoadingMore,
                                    onLoadMoreClick = { viewModel.loadMore() }
                                )
                            }
                        }
                    }
                }
                else -> {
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
                        val showHero = uiState.searchQuery.isBlank() && uiState.selectedSource == null && uiState.selectedTab != SpaceNewsTab.SAVED
                        itemsIndexed(
                            items = uiState.articles,
                            key = { _, item -> item.cacheKey },
                            contentType = { index, _ -> if (showHero && index == 0) "hero" else "story" }
                        ) { index, article ->
                            val onOpen = {
                                analytics.logEvent(
                                    AnalyticsEvents.NEWS_ARTICLE_OPENED,
                                    mapOf(
                                        AnalyticsParams.ARTICLE_ID to article.articleId.toString(),
                                        AnalyticsParams.CONTENT_TYPE to article.contentType,
                                        AnalyticsParams.NEWS_SITE to article.newsSite
                                    )
                                )
                                onArticleClick(article.cacheKey)
                            }
                            val onToggleBookmark = {
                                analytics.logEvent(
                                    AnalyticsEvents.NEWS_BOOKMARKED,
                                    mapOf(
                                        AnalyticsParams.ARTICLE_ID to article.articleId.toString(),
                                        AnalyticsParams.IS_BOOKMARKED to !article.isBookmarked
                                    )
                                )
                                viewModel.toggleBookmark(article)
                            }
                            if (showHero && index == 0) {
                                HeroNewsCard(
                                    article = article,
                                    onClick = onOpen,
                                    onImageClick = { previewImageArticle = article },
                                    onBookmarkToggle = onToggleBookmark
                                )
                            } else {
                                CompactNewsCard(
                                    article = article,
                                    onClick = onOpen,
                                    onImageClick = { previewImageArticle = article },
                                    onBookmarkToggle = onToggleBookmark
                                )
                            }
                        }
                        if (uiState.isLoadingMore || (uiState.hasMore && uiState.selectedTab != SpaceNewsTab.SAVED)) {
                            item(key = "pagination_footer", contentType = "footer") {
                                NewsPaginationFooter(
                                    isLoadingMore = uiState.isLoadingMore,
                                    onLoadMoreClick = { viewModel.loadMore() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSourcesDialog) {
        SpaceNewsSourcesDialog(
            viewModel = viewModel,
            uiState = uiState,
            onRequestNotificationPermission = onRequestNotificationPermission,
            onArticleClick = onArticleClick,
            onDismiss = { showSourcesDialog = false }
        )
    }
}

@Composable
internal fun spaceNewsViewModel(repository: SpaceNewsRepository): SpaceNewsViewModel {
    val application = LocalContext.current.applicationContext as AsteriaApplication
    return viewModel(
        factory = SpaceNewsViewModel.Factory(
            repository = repository,
            newsPreferences = application.newsPreferences,
            onNotifiedSourcesChanged = { NewsSourceNotificationWorker.syncSchedule(application) }
        )
    )
}

@Composable
internal fun SpaceNewsSourcesDialog(
    viewModel: SpaceNewsViewModel,
    uiState: SpaceNewsUiState,
    onRequestNotificationPermission: () -> Unit,
    onArticleClick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val analytics = LocalAnalyticsTracker.current
    NewsSourcesDialog(
        availableSources = uiState.availableSources,
        postsBySource = uiState.postsBySource,
        selectedSource = uiState.selectedSource,
        excludedSources = uiState.excludedSources,
        notifiedSources = uiState.notifiedSources,
        selectedTabLabel = uiState.selectedTab.label,
        isSavedTab = uiState.selectedTab == SpaceNewsTab.SAVED,
        loadingSources = uiState.loadingSources,
        attemptedSources = uiState.attemptedSources,
        sourceLoadErrors = uiState.sourceLoadErrors,
        onSelectSource = { source ->
            analytics.logEvent(
                AnalyticsEvents.NEWS_SOURCE_FILTERED,
                mapOf(AnalyticsParams.NEWS_SITE to (source ?: "all"))
            )
            viewModel.selectSource(source)
        },
        onToggleExcludeSource = { source ->
            viewModel.toggleExcludeSource(source)
        },
        onToggleNotifySource = { source ->
            if (viewModel.toggleNotifySource(source)) {
                onRequestNotificationPermission()
            }
        },
        onClearExcludedSources = {
            viewModel.clearExcludedSources()
        },
        onPrefetchSources = { sources ->
            viewModel.prefetchSources(sources)
        },
        onExpandSource = { source ->
            viewModel.loadPostsForSource(source, forceRefresh = true)
        },
        onArticleClick = { article ->
            analytics.logEvent(
                AnalyticsEvents.NEWS_ARTICLE_OPENED,
                mapOf(
                    AnalyticsParams.ARTICLE_ID to article.articleId.toString(),
                    AnalyticsParams.CONTENT_TYPE to article.contentType,
                    AnalyticsParams.NEWS_SITE to article.newsSite,
                    AnalyticsParams.SOURCE to "sources_popup"
                )
            )
            viewModel.cacheArticle(article)
            onArticleClick(article.cacheKey)
        },
        onDismiss = onDismiss
    )
}

@Composable
private fun HeroNewsCard(
    article: NewsArticleEntity,
    onClick: () -> Unit,
    onImageClick: () -> Unit,
    onBookmarkToggle: () -> Unit
) {
    val relTime = remember(article.publishedAtMillis, article.publishedAt) {
        formatRelativeNewsTime(article.publishedAtMillis, article.publishedAt)
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = asteriaCardColors(featured = true),
        border = asteriaOutline(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column {
            NewsArticleImage(
                imageUrl = article.imageUrl,
                contentDescription = article.title,
                onClick = onImageClick,
                showExpandBadge = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, top = 12.dp, end = 12.dp)
                    .height(190.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (article.newsSite.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = article.newsSite,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (relTime.isNotBlank()) {
                            Text(
                                text = relTime,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onBookmarkToggle, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = if (article.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (article.isBookmarked) "Remove bookmark" else "Bookmark article",
                            tint = if (article.isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (article.summary.isNotBlank()) {
                    Text(
                        text = article.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (article.relatedLaunchId != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RocketLaunch,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Linked launch mission",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactNewsCard(
    article: NewsArticleEntity,
    onClick: () -> Unit,
    onImageClick: () -> Unit,
    onBookmarkToggle: () -> Unit
) {
    val relTime = remember(article.publishedAtMillis, article.publishedAt) {
        formatRelativeNewsTime(article.publishedAtMillis, article.publishedAt)
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = asteriaCardColors(),
        border = asteriaOutline(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            NewsArticleImage(
                imageUrl = article.imageUrl,
                contentDescription = article.title,
                onClick = onImageClick,
                modifier = Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = listOfNotNull(
                            article.newsSite.takeIf { it.isNotBlank() },
                            relTime.takeIf { it.isNotBlank() }
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onBookmarkToggle, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = if (article.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (article.isBookmarked) "Remove bookmark" else "Bookmark article",
                            tint = if (article.isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (article.summary.isNotBlank()) {
                    Text(
                        text = article.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (article.relatedLaunchId != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RocketLaunch,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Linked launch",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NewsPaginationFooter(
    isLoadingMore: Boolean,
    onLoadMoreClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isLoadingMore) {
            AsteriaLoadingIndicator(size = 32.dp, contained = false)
        } else {
            FilledTonalButton(onClick = onLoadMoreClick) {
                Text("Load more")
            }
        }
    }
}
