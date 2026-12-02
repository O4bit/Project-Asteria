package space.o4bit.projectasteria.ui.components

import space.o4bit.projectasteria.R
import androidx.compose.ui.res.stringResource
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import space.o4bit.projectasteria.AsteriaApplication
import space.o4bit.projectasteria.analytics.AnalyticsEvents
import space.o4bit.projectasteria.analytics.AnalyticsParams
import space.o4bit.projectasteria.analytics.LocalAnalyticsTracker
import space.o4bit.projectasteria.data.model.news.NewsContentType
import space.o4bit.projectasteria.data.repository.SpaceNewsRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsDetailScreen(
    cacheKey: String,
    repository: SpaceNewsRepository,
    onBackClick: () -> Unit,
    onLaunchClick: (String) -> Unit
) {
    val context = LocalContext.current
    val application = context.applicationContext as AsteriaApplication
    val analytics = LocalAnalyticsTracker.current
    val scope = rememberCoroutineScope()
    val article by repository.observeArticle(cacheKey).collectAsStateWithLifecycle(initialValue = null)
    val relatedLaunchId = article?.relatedLaunchId
    val relatedLaunchFlow = remember(relatedLaunchId) {
        if (relatedLaunchId.isNullOrBlank()) {
            flowOf(null)
        } else {
            application.database.launchDao().getLaunchByIdFlow(relatedLaunchId)
        }
    }
    val relatedLaunch by relatedLaunchFlow.collectAsStateWithLifecycle(initialValue = null)
    var showInAppBrowser by remember { mutableStateOf(false) }
    var showImageViewer by remember(cacheKey) { mutableStateOf(false) }

    val currentArticle = article
    if (showInAppBrowser && currentArticle != null) {
        InAppBrowserDialog(
            url = currentArticle.url,
            onDismiss = { showInAppBrowser = false }
        )
    }
    val detailImageUrl = currentArticle?.imageUrl?.takeIf { it.isNotBlank() }
    if (showImageViewer && currentArticle != null && detailImageUrl != null) {
        FullscreenImageDialog(
            imageUrl = detailImageUrl,
            title = currentArticle.title,
            subtitle = currentArticle.newsSite.takeIf { it.isNotBlank() },
            onDismiss = { showImageViewer = false }
        )
    }

    val detailScroll = rememberScrollState()
    val hasScrolled by remember { derivedStateOf { detailScroll.value > 0 } }
    AsteriaFrostedScaffold(
        showHeaderBackdrop = hasScrolled,
        topBar = { backdrop ->
            AsteriaHeader(
                backdrop = backdrop,
                title = {
                    AsteriaTopBarTitle(
                        text = currentArticle?.newsSite?.takeIf { it.isNotBlank() } ?: stringResource(R.string.ui_article_details)
                    )
                },
                navigationIcon = {
                    AsteriaBackButton(onClick = onBackClick)
                },
                actions = {
                    if (currentArticle != null) {
                        IconButton(
                            onClick = {
                                val next = !currentArticle.isBookmarked
                                analytics.logEvent(
                                    AnalyticsEvents.NEWS_BOOKMARKED,
                                    mapOf(
                                        AnalyticsParams.ARTICLE_ID to currentArticle.articleId.toString(),
                                        AnalyticsParams.IS_BOOKMARKED to next
                                    )
                                )
                                scope.launch {
                                    repository.toggleBookmark(currentArticle.cacheKey, next)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (currentArticle.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = if (currentArticle.isBookmarked) "Remove bookmark" else "Bookmark article",
                                tint = if (currentArticle.isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, currentArticle.title)
                                    putExtra(Intent.EXTRA_TEXT, "${currentArticle.title}\n${currentArticle.url}")
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share article"))
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share article"
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (currentArticle == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                AsteriaLoadingIndicator()
            }
        } else {
            val contentTypeLabel = remember(currentArticle.contentType) {
                NewsContentType.fromApiValue(currentArticle.contentType).label
            }
            val publishedFormatted = remember(currentArticle.publishedAtMillis, currentArticle.publishedAt) {
                formatFullNewsTime(currentArticle.publishedAtMillis, currentArticle.publishedAt)
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(detailScroll)
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                NewsArticleImage(
                    imageUrl = currentArticle.imageUrl,
                    contentDescription = currentArticle.title,
                    onClick = { showImageViewer = true },
                    showExpandBadge = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .clip(RoundedCornerShape(22.dp))
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (currentArticle.newsSite.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = currentArticle.newsSite,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest
                    ) {
                        Text(
                            text = contentTypeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }

                SelectionContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = currentArticle.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val metadataLine = listOfNotNull(
                            currentArticle.authorsSummary.takeIf { it.isNotBlank() }?.let { "By $it" },
                            publishedFormatted.takeIf { it.isNotBlank() }
                        ).joinToString(" • ")
                        if (metadataLine.isNotBlank()) {
                            Text(
                                text = metadataLine,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (currentArticle.summary.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = currentArticle.summary,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.45f
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }
                    }
                }

                if (!relatedLaunchId.isNullOrBlank()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                analytics.logEvent(
                                    AnalyticsEvents.NEWS_RELATED_LAUNCH_OPENED,
                                    mapOf(
                                        AnalyticsParams.LAUNCH_ID to relatedLaunchId,
                                        AnalyticsParams.ARTICLE_ID to currentArticle.articleId.toString()
                                    )
                                )
                                onLaunchClick(relatedLaunchId)
                            },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.RocketLaunch,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "RELATED ROCKET LAUNCH",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = relatedLaunch?.name ?: "View Related Launch Mission",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (relatedLaunch != null) {
                                    Text(
                                        text = "${relatedLaunch?.statusName} • ${relatedLaunch?.net}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Open launch details"
                            )
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = {
                            analytics.logEvent(
                                AnalyticsEvents.NEWS_FULL_ARTICLE_OPENED,
                                mapOf(
                                    AnalyticsParams.SOURCE to "in_app",
                                    AnalyticsParams.NEWS_SITE to currentArticle.newsSite,
                                    AnalyticsParams.ARTICLE_ID to currentArticle.articleId.toString()
                                )
                            )
                            showInAppBrowser = true
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.ui_read_full_article),
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            analytics.logEvent(
                                AnalyticsEvents.NEWS_FULL_ARTICLE_OPENED,
                                mapOf(
                                    AnalyticsParams.SOURCE to "external",
                                    AnalyticsParams.NEWS_SITE to currentArticle.newsSite,
                                    AnalyticsParams.ARTICLE_ID to currentArticle.articleId.toString()
                                )
                            )
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(currentArticle.url)))
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenInBrowser,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Open in Browser")
                    }
                }
            }
        }
    }
}
