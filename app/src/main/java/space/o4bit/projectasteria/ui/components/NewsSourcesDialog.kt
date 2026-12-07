package space.o4bit.projectasteria.ui.components

import space.o4bit.projectasteria.ui.theme.asteriaOutline
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.flow.distinctUntilChanged
import space.o4bit.projectasteria.data.local.NewsArticleEntity

@Composable
fun NewsSourcesDialog(
    availableSources: List<String>,
    postsBySource: Map<String, List<NewsArticleEntity>>,
    selectedSource: String?,
    excludedSources: Set<String> = emptySet(),
    notifiedSources: Set<String> = emptySet(),
    selectedTabLabel: String,
    isSavedTab: Boolean,
    loadingSources: Set<String>,
    attemptedSources: Set<String>,
    sourceLoadErrors: Map<String, String>,
    onSelectSource: (String?) -> Unit,
    onToggleExcludeSource: (String) -> Unit = {},
    onToggleNotifySource: (String) -> Unit = {},
    onClearExcludedSources: () -> Unit = {},
    onPrefetchSources: (List<String>) -> Unit,
    onExpandSource: (String) -> Unit,
    onArticleClick: (NewsArticleEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var expandedSource by rememberSaveable { mutableStateOf(selectedSource) }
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

    val initialCounts = remember(selectedTabLabel) {
        postsBySource.mapValues { it.value.size }
    }

    val mergedSources = remember(availableSources, postsBySource.keys, initialCounts) {
        (postsBySource.keys + availableSources)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sortedWith(
                compareByDescending<String> { initialCounts[it] ?: 0 }
                    .thenBy { it.lowercase() }
            )
    }

    val filteredSources = remember(mergedSources, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            mergedSources
        } else {
            mergedSources.filter { it.lowercase().contains(q) }
        }
    }

    val listState = rememberLazyListState()

    LaunchedEffect(isSavedTab, filteredSources, listState) {
        if (!isSavedTab && filteredSources.isNotEmpty()) {
            snapshotFlow { listState.firstVisibleItemIndex }
                .distinctUntilChanged()
                .collect { firstVisible ->
                    val startIndex = firstVisible.coerceIn(0, filteredSources.lastIndex)
                    val prioritized = filteredSources.drop(startIndex) + filteredSources.take(startIndex)
                    onPrefetchSources(prioritized)
                }
        }
    }

    LaunchedEffect(searchQuery, filteredSources) {
        if (searchQuery.isNotBlank() && filteredSources.size == 1) {
            expandedSource = filteredSources.first()
        }
    }

    val totalCachedPosts = remember(postsBySource) {
        postsBySource.values.sumOf { it.size }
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
                    .heightIn(max = 640.dp),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = asteriaOutline(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                tonalElevation = 6.dp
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
                                text = "News Sources",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (!isSavedTab && loadingSources.isNotEmpty()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AsteriaLoadingIndicator(
                                        size = 20.dp,
                                        contained = false
                                    )
                                    Text(
                                        text = "${mergedSources.size} publishers • Pulling posts...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                Text(
                                    text = "${mergedSources.size} publishers • Tap a source to view posts",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close sources dialog"
                            )
                        }
                    }

                    if (excludedSources.isNotEmpty() || notifiedSources.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (notifiedSources.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                ) {
                                    Text(
                                        text = "${notifiedSources.size} alert${if (notifiedSources.size == 1) "" else "s"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (excludedSources.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                                    modifier = Modifier.clickable(onClick = onClearExcludedSources)
                                ) {
                                    Text(
                                        text = "${excludedSources.size} hidden • Tap to unhide all",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    AsteriaSearchBar(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "Search sources...",
                        searchContentDescription = null,
                        clearContentDescription = "Clear source search"
                    )

                    val isAllSelected = selectedSource == null
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                onSelectSource(null)
                                onDismiss()
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isAllSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                        },
                        border = BorderStroke(
                            if (isAllSelected) 1.5.dp else 1.dp,
                            if (isAllSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "All Sources",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$totalCachedPosts posts loaded in $selectedTabLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isAllSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    if (filteredSources.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Newspaper,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = if (searchQuery.isBlank()) {
                                        "No publishers available yet"
                                    } else {
                                        "No sources matching \"$searchQuery\""
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false),
                            contentPadding = PaddingValues(bottom = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(
                                items = filteredSources,
                                key = { it },
                                contentType = { "source_card" }
                            ) { source ->
                                val posts = postsBySource[source].orEmpty()
                                val isSelected = selectedSource == source
                                val isExcluded = excludedSources.any { it.equals(source, ignoreCase = true) }
                                val isNotified = notifiedSources.any { it.equals(source, ignoreCase = true) }
                                val isExpanded = expandedSource == source
                                val isLoadingThisSource = source in loadingSources
                                val hasAttempted = source in attemptedSources
                                val loadError = sourceLoadErrors[source]
                                SourceExpandableCard(
                                    source = source,
                                    posts = posts,
                                    isSelected = isSelected,
                                    isExcluded = isExcluded,
                                    isNotified = isNotified,
                                    isExpanded = isExpanded,
                                    isLoading = isLoadingThisSource,
                                    hasAttempted = hasAttempted,
                                    loadError = loadError,
                                    selectedTabLabel = selectedTabLabel,
                                    isSavedTab = isSavedTab,
                                    onToggleExpand = {
                                        if (isExpanded) {
                                            expandedSource = null
                                        } else {
                                            expandedSource = source
                                            if (!isSavedTab && (loadError != null || (!hasAttempted && !isLoadingThisSource))) {
                                                onExpandSource(source)
                                            }
                                        }
                                    },
                                    onFilterClick = {
                                        onSelectSource(source)
                                        onDismiss()
                                    },
                                    onToggleNotify = { onToggleNotifySource(source) },
                                    onToggleExclude = { onToggleExcludeSource(source) },
                                    onRetryLoad = { onExpandSource(source) },
                                    onArticleClick = { article ->
                                        onArticleClick(article)
                                        onDismiss()
                                    },
                                    onImageClick = { article ->
                                        previewImageArticle = article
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

@Composable
private fun SourceExpandableCard(
    source: String,
    posts: List<NewsArticleEntity>,
    isSelected: Boolean,
    isExcluded: Boolean,
    isNotified: Boolean,
    isExpanded: Boolean,
    isLoading: Boolean,
    hasAttempted: Boolean,
    loadError: String?,
    selectedTabLabel: String,
    isSavedTab: Boolean,
    onToggleExpand: () -> Unit,
    onFilterClick: () -> Unit,
    onToggleNotify: () -> Unit,
    onToggleExclude: () -> Unit,
    onRetryLoad: () -> Unit,
    onArticleClick: (NewsArticleEntity) -> Unit,
    onImageClick: (NewsArticleEntity) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = when {
            isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
            isExcluded -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.16f)
            else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
        },
        border = BorderStroke(
            if (isSelected) 1.5.dp else 1.dp,
            when {
                isSelected -> MaterialTheme.colorScheme.primary
                isExcluded -> MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            }
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = source,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isExcluded) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val baseSubtitle = when {
                        isExcluded -> "Hidden from feed"
                        posts.isNotEmpty() -> "${posts.size} post${if (posts.size == 1) "" else "s"}"
                        isSavedTab -> "No saved posts"
                        loadError != null -> "Failed to load • Tap to retry"
                        isLoading -> "Loading posts..."
                        hasAttempted -> "No posts in $selectedTabLabel"
                        else -> "Loading posts..."
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isLoading && !isExcluded) {
                            AsteriaLoadingIndicator(
                                size = 18.dp,
                                contained = false
                            )
                        }
                        Text(
                            text = baseSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isExcluded) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = onToggleNotify,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = if (isNotified) Icons.Filled.NotificationsActive else Icons.Outlined.NotificationsNone,
                        contentDescription = if (isNotified) "Disable alerts for $source" else "Notify when $source posts",
                        tint = if (isNotified) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onToggleExclude,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = if (isExcluded) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (isExcluded) "Show $source in feed" else "Hide $source from feed",
                        tint = if (isExcluded) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                TextButton(
                    onClick = onFilterClick,
                    enabled = !isExcluded,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Selected")
                    } else {
                        Text("Filter")
                    }
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse posts" else "Expand posts",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(tween(180)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(150)) + fadeOut(tween(150))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    )
                    when {
                        isLoading && posts.isEmpty() -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsteriaLoadingIndicator(
                                    size = 24.dp,
                                    contained = false
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Loading posts...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        posts.isEmpty() -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = loadError ?: "No posts available in $selectedTabLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                if (!isSavedTab) {
                                    TextButton(onClick = onRetryLoad) {
                                        Text("Retry")
                                    }
                                }
                            }
                        }
                        else -> {
                            val previewPosts = remember(posts) { posts.take(10) }
                            previewPosts.forEachIndexed { index, post ->
                                if (index > 0) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onArticleClick(post) }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    NewsArticleImage(
                                        imageUrl = post.imageUrl,
                                        contentDescription = post.title,
                                        onClick = { onImageClick(post) },
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = post.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val relTime = remember(post.publishedAtMillis, post.publishedAt) {
                                            formatRelativeNewsTime(post.publishedAtMillis, post.publishedAt)
                                        }
                                        if (relTime.isNotBlank()) {
                                            Text(
                                                text = relTime,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            if (!isSavedTab) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    TextButton(onClick = onFilterClick) {
                                        Text("Filter feed by $source")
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
