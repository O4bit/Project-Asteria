package space.o4bit.projectasteria.ui.components
import space.o4bit.projectasteria.ui.theme.asteriaOutline
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.unit.sp
import space.o4bit.projectasteria.utils.Constants
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import android.content.res.Configuration
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.request.ImageRequest
import kotlinx.coroutines.delay
import space.o4bit.projectasteria.R
import space.o4bit.projectasteria.data.model.EnhancedAstronomyPicture
import space.o4bit.projectasteria.ui.components.settings.AsteriaCard
import space.o4bit.projectasteria.ui.navigation.sharedElementIfAvailable
import space.o4bit.projectasteria.utils.TextUtils
@Composable
fun AstronomyPictureCard(
    enhancedPicture: EnhancedAstronomyPicture,
    modifier: Modifier = Modifier,
    onShareClick: () -> Unit = {},
    onCardClick: () -> Unit = {},
    onAddToHomeScreenClick: () -> Unit = {},
    onToggleFavorite: (Boolean) -> Unit = {}
) {
    val astronomyPicture = enhancedPicture.astronomyPicture
    var isImageLoaded by remember { mutableStateOf(false) }
    var showWebBrowser by remember { mutableStateOf(false) }
    val formattedDate = remember(astronomyPicture.date) {
        try {
            val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            val displayFormat = java.text.SimpleDateFormat("MMMM d, yyyy", java.util.Locale.US)
            val date = dateFormat.parse(astronomyPicture.date)
            date?.let { displayFormat.format(it) } ?: astronomyPicture.date
        } catch (_: Exception) {
            astronomyPicture.date
        }
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale = animateFloatAsState(targetValue = if (isPressed) 0.98f else 1f, label = "card_scale")
    AsteriaCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .graphicsLayer {
                val s = scale.value
                scaleX = s
                scaleY = s
            }
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onCardClick
            )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            val imageUrl = astronomyPicture.thumbnail?.takeIf { it.isNotBlank() }
                ?: astronomyPicture.url?.takeIf { it.isNotBlank() }
                ?: astronomyPicture.hdUrl?.takeIf { it.isNotBlank() }
            val isVideo = astronomyPicture.mediaType.equals("video", ignoreCase = true)
            val context = LocalContext.current
            val configuration = LocalConfiguration.current
            val isLandscapePhone = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE && configuration.smallestScreenWidthDp < 600
            val mediaHeight = if (isLandscapePhone) 190.dp else 280.dp
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, top = 10.dp)
                    .height(mediaHeight)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                when {
                    !isVideo && imageUrl != null -> {
                        val isGif = remember(imageUrl) { imageUrl.contains(".gif", ignoreCase = true) }
                        val imageRequest = remember(context, imageUrl, isGif) {
                            ImageRequest.Builder(context)
                                .data(imageUrl)
                                .apply {
                                    if (isGif) {
                                        decoderFactory(GifDecoder.Factory())
                                        crossfade(false)
                                    } else {
                                        crossfade(true)
                                    }
                                }
                                .build()
                        }
                        AsyncImage(
                            model = imageRequest,
                            contentDescription = astronomyPicture.title,
                            contentScale = ContentScale.Crop,
                            onSuccess = { isImageLoaded = true },
                            onError = { isImageLoaded = true },
                            modifier = Modifier
                                .sharedElementIfAvailable("apod-image-${astronomyPicture.date}")
                                .fillMaxSize()
                        )
                    }
                    isVideo -> {
                        val videoUrl = astronomyPicture.url?.takeIf { it.isNotBlank() }
                            ?: astronomyPicture.hdUrl?.takeIf { it.isNotBlank() }
                        var isPlayingInline by remember(videoUrl) { mutableStateOf(false) }
                        if (isPlayingInline && !videoUrl.isNullOrBlank()) {
                            ApodVideoPlayer(
                                videoUrl = videoUrl,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            val thumbnailUrl = astronomyPicture.thumbnail?.takeIf { it.isNotBlank() }
                                ?: space.o4bit.projectasteria.utils.VideoEmbedUtils.extractVideoThumbnailUrl(videoUrl ?: imageUrl)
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
                                    .clickable { isPlayingInline = true }
                            ) {
                                if (thumbnailUrl != null) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(thumbnailUrl)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = "Video Thumbnail",
                                        contentScale = ContentScale.Crop,
                                        onSuccess = { isImageLoaded = true },
                                        onError = { isImageLoaded = true },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    LaunchedEffect(Unit) { isImageLoaded = true }
                                }
                                Surface(
                                    shape = RoundedCornerShape(percent = 50),
                                    color = Color.Black.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = "APOD Video",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                FilledTonalIconButton(
                                    onClick = onCardClick,
                                    colors = androidx.compose.material3.IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = Color.Black.copy(alpha = 0.55f),
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(10.dp)
                                        .size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Fullscreen,
                                        contentDescription = "Open full screen video",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .align(Alignment.Center)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.65f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Play video",
                                        tint = Color.White,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Media not available",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LaunchedEffect(Unit) { isImageLoaded = true }
                    }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DateRange,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    val isFav = enhancedPicture.isFavorite
                    StarburstIconButton(
                        isActive = isFav,
                        activeIcon = Icons.Filled.Favorite,
                        inactiveIcon = Icons.Outlined.FavoriteBorder,
                        activeTint = MaterialTheme.colorScheme.error,
                        inactiveTint = MaterialTheme.colorScheme.onSurfaceVariant,
                        activeContainerColor = MaterialTheme.colorScheme.errorContainer,
                        inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentDescription = if (isFav) "Remove from favorites" else "Add to favorites",
                        onClick = { onToggleFavorite(!isFav) },
                        buttonSize = 38.dp,
                        iconSize = 20.dp
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = astronomyPicture.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FilledTonalIconButton(
                            onClick = { showWebBrowser = true },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = "Open APOD Webpage",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        FilledTonalIconButton(
                            onClick = onAddToHomeScreenClick,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.baseline_widgets_24),
                                contentDescription = "Add to Home Screen",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        FilledTonalIconButton(
                            onClick = onShareClick,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                if (!astronomyPicture.copyright.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    val linkColor = MaterialTheme.colorScheme.primary
                    val creditText = remember(astronomyPicture.copyright, linkColor) {
                        TextUtils.htmlToAnnotatedString(
                            html = astronomyPicture.copyright,
                            prefix = "Image Credit: ",
                            linkColor = linkColor
                        )
                    }
                    Text(
                        text = creditText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
    if (showWebBrowser) {
        val parts = astronomyPicture.date.split("-")
        val webUrl = if (parts.size == 3 && parts[0].length == 4) {
            val yy = parts[0].substring(2)
            val mm = parts[1]
            val dd = parts[2]
            "https://apod.nasa.gov/apod/ap$yy$mm$dd.html"
        } else {
            "https://apod.nasa.gov/apod/astropix.html"
        }
        InAppBrowserDialog(
            url = webUrl,
            onDismiss = { showWebBrowser = false }
        )
    }
}
@Composable
fun AstronomyExplanationCard(
    explanation: String,
    modifier: Modifier = Modifier,
    title: String? = null,
    date: String? = null,
    copyright: String? = null,
    onCardClick: () -> Unit = {}
) {
    val linkColor = MaterialTheme.colorScheme.primary
    val cleanExplanation = remember(explanation, linkColor) {
        TextUtils.htmlToAnnotatedString(
            html = explanation,
            linkColor = linkColor
        )
    }
    val context = LocalContext.current
    AsteriaCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "ABOUT THIS IMAGE",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                if (date != null) {
                    Text(
                        text = date,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (title != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (copyright != null && copyright.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                val creditText = remember(copyright, linkColor) {
                    TextUtils.htmlToAnnotatedString(
                        html = copyright,
                        prefix = "Image Credit: ",
                        linkColor = linkColor
                    )
                }
                Text(
                    text = creditText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                thickness = 1.dp
            )
            Spacer(modifier = Modifier.height(18.dp))
            SelectionContainer {
                Text(
                    text = cleanExplanation,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 17.sp,
                        lineHeight = 28.sp,
                        letterSpacing = 0.25.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Surface(
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(Constants.DISCORD_INVITE_URL))
                    context.startActivity(intent)
                },
                shape = RoundedCornerShape(percent = 50),
                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f),
                border = asteriaOutline(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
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
                        text = "Join our Discord community to discuss space & APOD!",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}