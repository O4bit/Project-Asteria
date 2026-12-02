package space.o4bit.projectasteria.ui
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.launch
import space.o4bit.projectasteria.R
import space.o4bit.projectasteria.data.local.LaunchEntity
import space.o4bit.projectasteria.data.local.NewsArticleEntity
import space.o4bit.projectasteria.data.model.EnhancedAstronomyPicture
import space.o4bit.projectasteria.ui.components.AstronomyPictureCard
import space.o4bit.projectasteria.ui.components.HomeSpaceNewsPreviewCard
import space.o4bit.projectasteria.ui.components.LocalFloatingNavBarHeight
import space.o4bit.projectasteria.ui.components.PinnedLaunchCard
import space.o4bit.projectasteria.ui.viewmodels.ApodUiState
import space.o4bit.projectasteria.utils.Constants
import space.o4bit.projectasteria.utils.TextUtils
@Composable
fun ImmersiveApodContent(
    state: ApodUiState.Success,
    onCardClick: () -> Unit,
    onToggleFavorite: (EnhancedAstronomyPicture) -> Unit,
    pinnedLaunches: List<LaunchEntity> = emptyList(),
    onLaunchClick: (String) -> Unit = {},
    onUnpinLaunch: (String) -> Unit = {},
    autoRemoveSetting: Boolean = false,
    neverAskSetting: Boolean = false,
    onUpdateAutoRemove: (Boolean) -> Unit = {},
    onUpdateNeverAsk: (Boolean) -> Unit = {},
    latestNews: List<NewsArticleEntity> = emptyList(),
    showSpaceNewsOnHome: Boolean = true,
    onNewsClick: () -> Unit = {},
    onNewsArticleClick: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val navOffsetState = LocalNavOffset.current
    androidx.compose.runtime.LaunchedEffect(scrollState) {
        androidx.compose.runtime.snapshotFlow { scrollState.value }
            .collect { scroll ->
                val fraction = ((scroll - 50f) / 200f).coerceIn(0f, 1f)
                navOffsetState.value = fraction
            }
    }
    val transitionRangePx = 650f
    val onSurface = MaterialTheme.colorScheme.onSurface
    val picture = state.picture
    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
        ) {
            if (pinnedLaunches.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            val fraction = (scrollState.value / transitionRangePx).coerceIn(0f, 1f)
                            alpha = (1f - fraction * 0.4f).coerceIn(0f, 1f)
                        }
                ) {
                    Column {
                        pinnedLaunches.forEach { launch ->
                            PinnedLaunchCard(
                                launch = launch,
                                onLaunchClick = { onLaunchClick(launch.id) },
                                onUnpinClick = { onUnpinLaunch(launch.id) },
                                autoRemoveSetting = autoRemoveSetting,
                                neverAskSetting = neverAskSetting,
                                onUpdateAutoRemove = onUpdateAutoRemove,
                                onUpdateNeverAsk = onUpdateNeverAsk
                            )
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(0f)
                    .graphicsLayer {
                        val scrollVal = scrollState.value.toFloat()
                        val fraction = (scrollVal / transitionRangePx).coerceIn(0f, 1f)
                        val cardScale = 1f - fraction * 0.08f
                        alpha = (1f - fraction * 0.4f).coerceIn(0f, 1f)
                        scaleX = cardScale
                        scaleY = cardScale
                        translationY = scrollVal * 0.5f
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
                    }
            ) {
                AstronomyPictureCard(
                    enhancedPicture = picture,
                    onCardClick = onCardClick,
                    onToggleFavorite = { onToggleFavorite(picture) }
                )
            }
            Box(
                modifier = Modifier
                    .zIndex(1f)
                    .graphicsLayer {
                        val fraction = (scrollState.value / transitionRangePx).coerceIn(0f, 1f)
                        val previewScale = (1f - fraction * 0.05f).coerceIn(0f, 1f)
                        alpha = (1f - fraction * 1.5f).coerceIn(0f, 1f)
                        scaleX = previewScale
                        scaleY = previewScale
                        translationY = fraction * 80f
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
                    }
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clickable {
                            scope.launch { scrollState.animateScrollTo(600) }
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "ABOUT THIS IMAGE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    letterSpacing = 1.sp
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "• Tap or scroll to read",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = picture.astronomyPicture.explanation,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Scroll down to read full explanation",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
            if (showSpaceNewsOnHome) {
                HomeSpaceNewsPreviewCard(
                    headlines = latestNews,
                    onSeeAllClick = onNewsClick,
                    onArticleClick = onNewsArticleClick,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(2f)
                    .graphicsLayer {
                        val fraction = (scrollState.value / transitionRangePx).coerceIn(0f, 1f)
                        val textAlpha = ((fraction - 0.12f) / 0.78f).coerceIn(0f, 1f)
                        alpha = textAlpha
                        translationY = (1f - textAlpha) * 40f
                    }
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    shadowElevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    ) {
                        SelectionContainer {
                            Column {
                                Text(
                                    text = picture.astronomyPicture.title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = onSurface,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = picture.astronomyPicture.date,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = onSurface.copy(alpha = 0.75f),
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center
                                )
                                if (!picture.astronomyPicture.copyright.isNullOrBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    val linkColor = MaterialTheme.colorScheme.primary
                                    val creditText = remember(picture.astronomyPicture.copyright, linkColor) {
                                        TextUtils.htmlToAnnotatedString(
                                            html = picture.astronomyPicture.copyright,
                                            prefix = "Image Credit: ",
                                            linkColor = linkColor
                                        )
                                    }
                                    Text(
                                        text = creditText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = onSurface.copy(alpha = 0.85f),
                                        modifier = Modifier.fillMaxWidth(),
                                        textAlign = TextAlign.Center
                                    )
                                }
                                Spacer(Modifier.height(20.dp))
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                ) {}
                                Spacer(Modifier.height(20.dp))
                                val linkColor = MaterialTheme.colorScheme.primary
                                val explanationText = remember(picture.astronomyPicture.explanation, linkColor) {
                                    TextUtils.htmlToAnnotatedString(
                                        html = picture.astronomyPicture.explanation,
                                        linkColor = linkColor
                                    )
                                }
                                Text(
                                    text = explanationText,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.55f
                                    ),
                                    color = onSurface,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        Spacer(Modifier.height(24.dp))
                        val context = LocalContext.current
                        Surface(
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(Constants.DISCORD_INVITE_URL))
                                context.startActivity(intent)
                            },
                            shape = RoundedCornerShape(percent = 50),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_discord),
                                    contentDescription = "Discord",
                                    modifier = Modifier.size(22.dp),
                                    tint = Color.Unspecified
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Join the discord server to talk about project asteria and get important announcements!",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(Modifier.height(28.dp))
                        Text(
                            text = "↑ Scroll up to return",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            Spacer(Modifier.height(LocalFloatingNavBarHeight.current + 24.dp))
        }
    }
}