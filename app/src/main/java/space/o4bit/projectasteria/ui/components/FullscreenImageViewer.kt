package space.o4bit.projectasteria.ui.components
import android.app.Activity
import android.app.DownloadManager
import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.os.Environment
import android.util.Log
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import space.o4bit.projectasteria.ui.navigation.sharedElementIfAvailable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import space.o4bit.projectasteria.R
import space.o4bit.projectasteria.data.model.AstronomyPicture
import space.o4bit.projectasteria.ui.icons.WallpaperIcon
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
@Composable
fun FullscreenImageViewer(
    astronomyPicture: AstronomyPicture,
    onBackPressed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity
    DisposableEffect(activity) {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR
        onDispose {
            restoreActivityOrientation(activity)
        }
    }
    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val displayFormat = SimpleDateFormat("MMMM d, yyyy", Locale.US)
    val formattedDate = try {
        dateFormat.parse(astronomyPicture.date)?.let {
            displayFormat.format(it)
        } ?: astronomyPicture.date
    } catch (_: Exception) {
        astronomyPicture.date
    }
    if (astronomyPicture.mediaType.equals("video", ignoreCase = true)) {
        val videoUrl = astronomyPicture.url?.takeIf { it.isNotBlank() }
            ?: astronomyPicture.hdUrl?.takeIf { it.isNotBlank() }
        if (!videoUrl.isNullOrBlank()) {
            var showVideoControls by remember { mutableStateOf(true) }
            val videoControlsAlpha by animateFloatAsState(
                targetValue = if (showVideoControls) 1f else 0f,
                label = "videoControlsAlpha"
            )
            LaunchedEffect(showVideoControls) {
                if (showVideoControls) {
                    try {
                        delay(4000)
                        showVideoControls = false
                    } catch (_: Exception) {}
                }
            }
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { showVideoControls = !showVideoControls }
                        )
                    }
            ) {
                ApodVideoPlayer(
                    videoUrl = videoUrl,
                    showExternalButton = false,
                    showFullscreenButton = false,
                    modifier = Modifier.fillMaxSize()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(videoControlsAlpha)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                    Color.Transparent
                                )
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(
                        onClick = onBackPressed,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.arrowback),
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = astronomyPicture.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalIconButton(
                        onClick = { toggleActivityOrientation(activity) },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ScreenRotation,
                            contentDescription = "Rotate Screen",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    FilledTonalIconButton(
                        onClick = { shareImageOnly(context, astronomyPicture) },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.share),
                            contentDescription = "Share",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    FilledTonalIconButton(
                        onClick = { openVideoInExternalApp(context, videoUrl) },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open in External Player",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        } else {
            onBackPressed()
        }
        return
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var showControls by remember { mutableStateOf(true) }
    val controlsAlpha by animateFloatAsState(
        targetValue = if (showControls) 1f else 0f,
        label = "controlsAlpha"
    )
    var showWallpaperDialog by remember { mutableStateOf(false) }
    LaunchedEffect(showControls) {
        if (showControls) {
            try {
                delay(3000)
                if (showControls) {
                    showControls = false
                }
            } catch (_: Exception) {
            }
        }
    }
    if (showWallpaperDialog) {
        val wallpaperOptions = listOf(
            "Home Screen" to WallpaperManager.FLAG_SYSTEM,
            "Lock Screen" to WallpaperManager.FLAG_LOCK,
            "Both Screens" to (WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
        )
        var selectedOption by remember { mutableStateOf(wallpaperOptions[2]) }
        AlertDialog(
            onDismissRequest = { showWallpaperDialog = false },
            title = { Text("Set as Wallpaper") },
            text = {
                Column {
                    Text("Select where to apply the wallpaper:")
                    Spacer(modifier = Modifier.height(16.dp))
                    wallpaperOptions.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedOption = option }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedOption == option,
                                onClick = { selectedOption = option }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(option.first)
                        }
                    }
                }
            },
            confirmButton = {
                FilledTonalButton(
                    onClick = {
                        showWallpaperDialog = false
                        coroutineScope.launch {
                            val success = downloadAndSetWallpaper(
                                context,
                                astronomyPicture,
                                selectedOption.second
                            )
                            val message = if (success) {
                                "Wallpaper set successfully"
                            } else {
                                "Failed to set wallpaper"
                            }
                            snackbarHostState.showSnackbar(message)
                        }
                    }
                ) {
                    Text("Set Wallpaper")
                }
            },
            dismissButton = {
                TextButton(onClick = { showWallpaperDialog = false }) {
                    Text("Cancel")
                }
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val cornerRadius by animateDpAsState(
        targetValue = if (scale <= 1.01f) 20.dp else 0.dp,
        label = "viewerCornerRadius"
    )
    val horizontalInset by animateDpAsState(
        targetValue = if (scale <= 1.01f) 12.dp else 0.dp,
        label = "viewerHorizontalInset"
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        showControls = !showControls
                    },
                    onDoubleTap = {
                        if (scale > 1.01f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                        }
                    }
                )
            }
    ) {
        val imageUrl = astronomyPicture.hdUrl ?: astronomyPicture.url
        @Suppress("DEPRECATION")
        val state = rememberTransformableState { zoomChange, offsetChange, _ ->
            scale = (scale * zoomChange).coerceIn(1f, 5f)
            if (scale <= 1.01f) offset = Offset.Zero else offset += offsetChange
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y
                )
                .transformable(state = state)
                .padding(horizontal = horizontalInset)
                .clip(RoundedCornerShape(cornerRadius))
        ) {
            val isGif = imageUrl?.contains(".gif", ignoreCase = true) == true
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(imageUrl)
                    .apply {
                        if (isGif) {
                            decoderFactory(GifDecoder.Factory())
                            crossfade(false)
                        } else {
                            crossfade(true)
                        }
                    }
                    .diskCachePolicy(coil.request.CachePolicy.ENABLED)
                    .build(),
                contentDescription = astronomyPicture.title,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .sharedElementIfAvailable("apod-image-${astronomyPicture.date}")
                    .fillMaxSize()
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(controlsAlpha)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                            Color.Transparent
                        )
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalIconButton(
                onClick = onBackPressed,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.arrowback),
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = astronomyPicture.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            FilledTonalIconButton(
                onClick = { toggleActivityOrientation(activity) },
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ScreenRotation,
                    contentDescription = "Rotate Screen",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .alpha(controlsAlpha)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                        )
                    )
                )
                .navigationBarsPadding()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            FilledTonalIconButton(
                onClick = {
                    val success = downloadImage(context, astronomyPicture)
                    coroutineScope.launch {
                        val message = if (success) {
                            "Downloading image..."
                        } else {
                            "Failed to download image"
                        }
                        snackbarHostState.showSnackbar(message)
                    }
                },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.download),
                    contentDescription = "Download Image",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(24.dp)
                )
            }
            FilledTonalIconButton(
                onClick = { shareImageOnly(context, astronomyPicture) },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.share),
                    contentDescription = "Share Image",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(24.dp)
                )
            }
            FilledTonalIconButton(
                onClick = { showWallpaperDialog = true },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = WallpaperIcon,
                    contentDescription = "Set as Wallpaper",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(24.dp)
                )
            }
            FilledTonalIconButton(
                onClick = {
                    if (scale > 1.01f) {
                        scale = 1f
                        offset = Offset.Zero
                    } else {
                        scale = 2.5f
                    }
                },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (scale > 1.01f) Icons.Default.ZoomOut else Icons.Default.ZoomIn,
                    contentDescription = if (scale > 1.01f) "Reset Zoom" else "Zoom In",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 80.dp)
        ) { snackbarData ->
            Snackbar(
                snackbarData = snackbarData,
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface
            )
        }
    }
}
@Composable
fun FullscreenImageDialog(
    imageUrl: String,
    title: String,
    subtitle: String? = null,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            decorFitsSystemWindows = false
        )
    ) {
        val context = LocalContext.current
        val activity = context as? Activity
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        DisposableEffect(dialogWindow, activity) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR
            dialogWindow?.let { win ->
                WindowCompat.setDecorFitsSystemWindows(win, false)
                val controller = WindowCompat.getInsetsController(win, win.decorView)
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            }
            activity?.window?.let { win ->
                val controller = WindowCompat.getInsetsController(win, win.decorView)
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            }
            onDispose {
                restoreActivityOrientation(activity)
                dialogWindow?.let { win ->
                    WindowCompat.getInsetsController(win, win.decorView).show(WindowInsetsCompat.Type.systemBars())
                }
                activity?.window?.let { win ->
                    WindowCompat.getInsetsController(win, win.decorView).show(WindowInsetsCompat.Type.systemBars())
                }
            }
        }

        val snackbarHostState = remember { SnackbarHostState() }
        val coroutineScope = rememberCoroutineScope()
        var showControls by remember { mutableStateOf(true) }
        val controlsAlpha by animateFloatAsState(
            targetValue = if (showControls) 1f else 0f,
            label = "dialogControlsAlpha"
        )
        LaunchedEffect(showControls) {
            if (showControls) {
                try {
                    delay(3000)
                    if (showControls) {
                        showControls = false
                    }
                } catch (_: Exception) {
                }
            }
        }

        var scale by remember(imageUrl) { mutableFloatStateOf(1f) }
        var offset by remember(imageUrl) { mutableStateOf(Offset.Zero) }
        val cornerRadius by animateDpAsState(
            targetValue = if (scale <= 1.01f) 20.dp else 0.dp,
            label = "dialogCornerRadius"
        )
        val horizontalInset by animateDpAsState(
            targetValue = if (scale <= 1.01f) 12.dp else 0.dp,
            label = "dialogHorizontalInset"
        )

        @Suppress("DEPRECATION")
        val transformState = rememberTransformableState { zoomChange, offsetChange, _ ->
            scale = (scale * zoomChange).coerceIn(1f, 5f)
            if (scale <= 1.01f) offset = Offset.Zero else offset += offsetChange
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(imageUrl) {
                    detectTapGestures(
                        onTap = { showControls = !showControls },
                        onDoubleTap = {
                            if (scale > 1.01f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                scale = 2.5f
                            }
                        }
                    )
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
                    .transformable(state = transformState)
                    .padding(horizontal = horizontalInset)
                    .clip(RoundedCornerShape(cornerRadius))
            ) {
                val isGif = imageUrl.contains(".gif", ignoreCase = true)
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(imageUrl)
                        .apply {
                            if (isGif) {
                                decoderFactory(GifDecoder.Factory())
                                crossfade(false)
                            } else {
                                crossfade(true)
                            }
                        }
                        .diskCachePolicy(coil.request.CachePolicy.ENABLED)
                        .build(),
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(controlsAlpha)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                Color.Transparent
                            )
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalIconButton(
                    onClick = { toggleActivityOrientation(activity) },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ScreenRotation,
                        contentDescription = "Rotate Screen",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .alpha(controlsAlpha)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                            )
                        )
                    )
                    .navigationBarsPadding()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                FilledTonalIconButton(
                    onClick = {
                        val success = downloadImageUrl(context, imageUrl, title)
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(
                                if (success) "Downloading image..." else "Failed to download image"
                            )
                        }
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.download),
                        contentDescription = "Download Image",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
                FilledTonalIconButton(
                    onClick = { shareImageUrl(context, imageUrl) },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.share),
                        contentDescription = "Share Image",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
                FilledTonalIconButton(
                    onClick = {
                        if (scale > 1.01f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                        }
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (scale > 1.01f) Icons.Default.ZoomOut else Icons.Default.ZoomIn,
                        contentDescription = if (scale > 1.01f) "Reset Zoom" else "Zoom In",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 80.dp)
            ) { snackbarData ->
                Snackbar(
                    snackbarData = snackbarData,
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface
                )
            }
        }
    }
}

private fun downloadImageUrl(
    context: Context,
    imageUrl: String,
    title: String,
    description: String = "Project Asteria Image"
): Boolean {
    return try {
        val request = DownloadManager.Request(imageUrl.toUri())
        val sanitizedTitle = title.replace(Regex("[^A-Za-z0-9._-]"), "_").take(60).ifEmpty { "Asteria" }
        val filename = "${sanitizedTitle}_${System.currentTimeMillis()}.jpg"
        request.apply {
            setTitle("Downloading: $title")
            setDescription(description)
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationInExternalPublicDir(Environment.DIRECTORY_PICTURES, "Asteria/$filename")
        }
        val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        downloadManager.enqueue(request)
        true
    } catch (e: Exception) {
        e.printStackTrace()
        false
    }
}

private fun shareImageUrl(context: Context, imageUrl: String) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, imageUrl)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share Space Image"))
}

private fun downloadImage(context: Context, astronomyPicture: AstronomyPicture): Boolean {
    val imageUrl = astronomyPicture.hdUrl ?: astronomyPicture.url ?: return false
    return downloadImageUrl(
        context = context,
        imageUrl = imageUrl,
        title = "NASA_${astronomyPicture.title}_${astronomyPicture.date}",
        description = "NASA Astronomy Picture"
    )
}
private fun shareImageOnly(context: Context, astronomyPicture: AstronomyPicture) {
    val imageUrl = astronomyPicture.hdUrl ?: astronomyPicture.url ?: return
    shareImageUrl(context, imageUrl)
}
@Composable
fun ZoomableImage(
    model: Any,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var imageSize by remember { mutableStateOf(IntSize.Zero) }
    val maxX = (imageSize.width * (scale - 1) / 2f)
    val maxY = (imageSize.height * (scale - 1) / 2f)
    @Suppress("DEPRECATION")
    val state = rememberTransformableState { zoomChange, offsetChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 5f)
        val newOffsetX = offset.x + offsetChange.x
        val newOffsetY = offset.y + offsetChange.y
        offset = if (scale > 1f) {
            Offset(
                x = newOffsetX.coerceIn(-maxX, maxX),
                y = newOffsetY.coerceIn(-maxY, maxY)
            )
        } else {
            Offset.Zero
        }
    }
    LaunchedEffect(model) {
        scale = 1f
        offset = Offset.Zero
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .transformable(
                state = state,
                lockRotationOnZoomPan = true
            )
    ) {
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                }
                .onSizeChanged { size -> imageSize = size }
        )
    }
}
private suspend fun downloadAndSetWallpaper(
    context: Context,
    astronomyPicture: AstronomyPicture,
    wallpaperType: Int = WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
): Boolean {
    try {
        val imageUrl = astronomyPicture.hdUrl ?: astronomyPicture.url ?: return false
        val wallpaperManager = WallpaperManager.getInstance(context)
        val fileName = "temp_wallpaper_${System.currentTimeMillis()}.jpg"
        val cacheDir = context.cacheDir
        val wallpaperDir = File(cacheDir, "wallpapers")
        if (!wallpaperDir.exists()) {
            wallpaperDir.mkdirs()
        }
        val wallpaperFile = File(wallpaperDir, fileName)
        withContext(Dispatchers.IO) {
            try {
                val request = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .size(Size.ORIGINAL)
                    .allowHardware(false)
                    .build()
                val imageLoader = ImageLoader(context)
                val result = (imageLoader.execute(request) as SuccessResult).drawable
                val bitmap = (result as BitmapDrawable).bitmap
                FileOutputStream(wallpaperFile).use { outputStream ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 100, outputStream)
                }
                val scaledBitmap = decodeSampledBitmapFromFile(
                    wallpaperFile.absolutePath,
                    Resources.getSystem().displayMetrics.widthPixels,
                    Resources.getSystem().displayMetrics.heightPixels
                )
                try {
                    wallpaperManager.setBitmap(
                        scaledBitmap,
                        null,
                        true,
                        wallpaperType
                    )
                    return@withContext true
                } catch (e: IOException) {
                    Log.e("Wallpaper", "Error setting wallpaper", e)
                    return@withContext false
                } finally {
                    scaledBitmap?.recycle()
                    if (bitmap != scaledBitmap) {
                        bitmap.recycle()
                    }
                    wallpaperFile.delete()
                }
            } catch (e: Exception) {
                Log.e("Wallpaper", "Error downloading image", e)
                return@withContext false
            }
        }
        return true
    } catch (e: Exception) {
        Log.e("Wallpaper", "Error in wallpaper process", e)
        return false
    }
}
private fun decodeSampledBitmapFromFile(filePath: String, reqWidth: Int, reqHeight: Int): Bitmap? {
    return try {
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeFile(filePath, options)
        options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
        options.inJustDecodeBounds = false
        BitmapFactory.decodeFile(filePath, options)
    } catch (e: Exception) {
        Log.e("Wallpaper", "Error decoding bitmap", e)
        null
    }
}
private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
    val (height, width) = options.outHeight to options.outWidth
    var inSampleSize = 1
    if (height > reqHeight || width > reqWidth) {
        val halfHeight = height / 2
        val halfWidth = width / 2
        while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
            inSampleSize *= 2
        }
    }
    return inSampleSize
}