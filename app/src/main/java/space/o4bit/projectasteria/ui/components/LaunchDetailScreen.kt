package space.o4bit.projectasteria.ui.components
import space.o4bit.projectasteria.R
import androidx.compose.ui.res.stringResource
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.work.WorkManager
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import space.o4bit.projectasteria.AsteriaApplication
import space.o4bit.projectasteria.data.local.LaunchEntity
import space.o4bit.projectasteria.data.repository.LaunchRepository
import space.o4bit.projectasteria.data.worker.LaunchReminderScheduler
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaunchDetailScreen(
    launchId: String,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val application = context.applicationContext as AsteriaApplication
    val launchDao = remember { application.database.launchDao() }
    val reminderPrefs = remember { application.reminderPreferences }
    val bgPrefs = remember { application.backgroundPreferences }
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val launch by launchDao.getLaunchByIdFlow(launchId).collectAsState(initial = null)
    val remindedIds by reminderPrefs.remindedLaunchIds.collectAsState(initial = emptySet())
    val isReminded = remindedIds.contains(launchId)
    val pinnedIds by bgPrefs.pinnedLaunchIds.collectAsState(initial = emptySet())
    val isPinned = pinnedIds.contains(launchId)
    val launchRepository = remember(application) {
        LaunchRepository(
            launchDao = launchDao,
            sortingPreferences = application.sortingPreferences
        )
    }
    var fetchedLaunch by remember(launchId) { mutableStateOf<LaunchEntity?>(null) }
    var loadFailed by remember(launchId) { mutableStateOf(false) }
    var retryNonce by remember(launchId) { mutableIntStateOf(0) }
    var showImageViewer by remember(launchId) { mutableStateOf(false) }
    LaunchedEffect(launchId, launch, retryNonce) {
        if (launch == null && fetchedLaunch == null) {
            loadFailed = false
            val fetched = launchRepository.fetchAndCacheLaunchById(launchId)
            if (fetched == null) {
                loadFailed = true
            } else {
                fetchedLaunch = fetched
            }
        } else {
            loadFailed = false
        }
    }
    val currentLaunch = launch ?: fetchedLaunch
    val isPastMission = remember(currentLaunch) {
        currentLaunch != null && (
            currentLaunch.statusName.contains("Success", ignoreCase = true) ||
                currentLaunch.statusName.contains("Failure", ignoreCase = true) ||
                currentLaunch.statusName.contains("Partial", ignoreCase = true) ||
                (currentLaunch.netMillis > 0L &&
                    currentLaunch.netMillis < System.currentTimeMillis() - 6L * 3600L * 1000L)
            )
    }
    val detailScroll = rememberScrollState()
    val hasScrolled by remember { derivedStateOf { detailScroll.value > 0 } }
    AsteriaFrostedScaffold(
        showHeaderBackdrop = hasScrolled,
        topBar = { backdrop ->
            AsteriaHeader(
                backdrop = backdrop,
                title = { AsteriaTopBarTitle(stringResource(R.string.ui_launch_details)) },
                navigationIcon = {
                    AsteriaBackButton(onClick = onBackClick)
                },
                actions = {
                    if (!isPastMission) {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                scope.launch {
                                    bgPrefs.togglePinLaunch(launchId)
                                    space.o4bit.projectasteria.widget.LaunchAppWidgetProvider.updateAllWidgets(context)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.PushPin,
                                contentDescription = if (isPinned) "Unpin from Widget" else "Pin to Widget",
                                tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (currentLaunch == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                if (loadFailed) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            text = "Unable to load launch details",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FilledTonalButton(onClick = { retryNonce++ }) {
                            Text("Retry")
                        }
                    }
                } else {
                    AsteriaLoadingIndicator(
                        label = "Loading mission telemetry..."
                    )
                }
            }
        } else {
            val heroImageUrl = currentLaunch.image?.takeIf { it.isNotBlank() }
            if (showImageViewer && heroImageUrl != null) {
                FullscreenImageDialog(
                    imageUrl = heroImageUrl,
                    title = currentLaunch.name,
                    subtitle = currentLaunch.providerName?.takeIf { it.isNotBlank() },
                    onDismiss = { showImageViewer = false }
                )
            }
            val configuration = LocalConfiguration.current
            val isTablet = configuration.smallestScreenWidthDp >= 600
            if (isTablet) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        LaunchHeroImage(
                            imageUrl = currentLaunch.image,
                            title = currentLaunch.name,
                            isTablet = true,
                            onClick = { showImageViewer = true }
                        )
                        Text(
                            text = currentLaunch.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold
                        )
                        EfficientCountdown(
                            launchNet = currentLaunch.net,
                            statusName = currentLaunch.statusName
                        )
                        if (!isPastMission) {
                            ReminderButton(
                                isReminded = isReminded,
                                onToggle = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    scope.launch {
                                        val scheduler = LaunchReminderScheduler(WorkManager.getInstance(context))
                                        if (isReminded) {
                                            reminderPrefs.removeReminder(launchId)
                                            scheduler.cancel(launchId)
                                        } else {
                                            val scheduled = scheduler.schedule(currentLaunch)
                                            if (scheduled) {
                                                reminderPrefs.setReminder(launchId)
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .weight(1.2f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        LaunchStatusAndDetails(currentLaunch = currentLaunch)
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(detailScroll)
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                ) {
                    LaunchHeroImage(
                        imageUrl = currentLaunch.image,
                        title = currentLaunch.name,
                        isTablet = false,
                        onClick = { showImageViewer = true }
                    )
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = currentLaunch.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold
                        )
                        EfficientCountdown(
                            launchNet = currentLaunch.net,
                            statusName = currentLaunch.statusName
                        )
                        if (!isPastMission) {
                            ReminderButton(
                                isReminded = isReminded,
                                onToggle = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    scope.launch {
                                        val scheduler = LaunchReminderScheduler(WorkManager.getInstance(context))
                                        if (isReminded) {
                                            reminderPrefs.removeReminder(launchId)
                                            scheduler.cancel(launchId)
                                        } else {
                                            val scheduled = scheduler.schedule(currentLaunch)
                                            if (scheduled) {
                                                reminderPrefs.setReminder(launchId)
                                            }
                                        }
                                    }
                                }
                            )
                        }
                        LaunchStatusAndDetails(currentLaunch = currentLaunch)
                    }
                }
            }
        }
    }
}

@Composable
private fun LaunchHeroImage(
    imageUrl: String?,
    title: String,
    isTablet: Boolean,
    onClick: () -> Unit
) {
    val validUrl = remember(imageUrl) {
        imageUrl?.trim()?.takeIf {
            it.startsWith("https://", ignoreCase = true) ||
                it.startsWith("http://", ignoreCase = true)
        }
    }
    if (validUrl == null) return
    var loadFailed by remember(validUrl) { mutableStateOf(false) }
    if (loadFailed) return
    val context = LocalContext.current
    val baseModifier = if (isTablet) {
        Modifier
            .fillMaxWidth()
            .height(280.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .height(260.dp)
    }
    Box(
        modifier = baseModifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(validUrl)
                .crossfade(true)
                .build(),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            onError = { loadFailed = true },
            modifier = Modifier.fillMaxSize()
        )
        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.55f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
                .size(32.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Fullscreen,
                    contentDescription = "Expand image",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun LaunchStatusAndDetails(currentLaunch: LaunchEntity) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = asteriaCardColors(featured = true),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Status",
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Status: ${currentLaunch.statusName}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (currentLaunch.statusDescription.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = currentLaunch.statusDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = asteriaCardColors(),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!currentLaunch.providerName.isNullOrEmpty()) {
                DetailRow(label = "Provider", value = currentLaunch.providerName)
            }
            val formattedDate = remember(currentLaunch.net) {
                val parsed = runCatching { Instant.parse(currentLaunch.net) }.getOrNull()
                if (parsed != null) {
                    val formatter = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.FULL, FormatStyle.SHORT)
                        .withZone(ZoneId.systemDefault())
                    formatter.format(parsed)
                } else {
                    currentLaunch.net
                }
            }
            DetailRow(label = "Scheduled", value = formattedDate)
            if (!currentLaunch.locationName.isNullOrEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Place,
                        contentDescription = "Location",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = currentLaunch.locationName,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (!currentLaunch.padName.isNullOrEmpty()) {
                DetailRow(label = "Pad", value = currentLaunch.padName)
            }
        }
    }
    if (!currentLaunch.missionName.isNullOrEmpty() || !currentLaunch.missionDescription.isNullOrEmpty()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = asteriaCardColors(),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                if (!currentLaunch.missionName.isNullOrEmpty()) {
                    Text(
                        text = "Mission: ${currentLaunch.missionName}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (!currentLaunch.missionDescription.isNullOrEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = currentLaunch.missionDescription,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.animateContentSize()
                    )
                }
            }
        }
    }
}
@Composable
fun EfficientCountdown(
    launchNet: String,
    statusName: String = ""
) {
    val netMillis = remember(launchNet) {
        LaunchRepository.parseLaunchInstant(launchNet)?.toEpochMilli() ?: -1L
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = asteriaCardColors(featured = true),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val isCompletedHeader = statusName.contains("Success", ignoreCase = true) ||
                statusName.contains("Failure", ignoreCase = true) ||
                statusName.contains("Partial", ignoreCase = true) ||
                (netMillis > 0L && netMillis < System.currentTimeMillis() - 6L * 3600L * 1000L)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PulsingBeaconDot(
                    color = MaterialTheme.colorScheme.primary,
                    size = 7.dp,
                    pulsing = !isCompletedHeader
                )
                Text(
                    text = if (isCompletedHeader) "MISSION STATUS" else "T-MINUS COUNTDOWN",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            CosmicCountdownTicker(
                netMillis = netMillis,
                statusName = statusName,
                compact = false
            )
        }
    }
}
@Composable
fun ReminderButton(
    isReminded: Boolean,
    onToggle: () -> Unit
) {
    val icon = if (isReminded) Icons.Filled.Notifications else Icons.Outlined.Notifications
    val label = if (isReminded) "Reminder Set" else "Set Reminder"
    val containerColor = if (isReminded) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
    Button(
        onClick = onToggle,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = if (isReminded) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = label, fontWeight = FontWeight.Medium)
    }
}
@Composable
private fun DetailRow(label: String, value: String) {
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = "$label: $value",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
