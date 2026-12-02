package space.o4bit.projectasteria.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun OrbitalLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    label: String? = null
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val infiniteTransition = rememberInfiniteTransition(label = "orbital_loader")
    val innerAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "inner_orbit_angle"
    )
    val outerAngle by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outer_orbit_angle"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "planet_glow_pulse"
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val maxR = this.size.minDimension / 2f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.34f),
                        primaryColor.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxR * 0.62f * glowPulse
                ),
                radius = maxR * 0.62f * glowPulse,
                center = center
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.85f),
                        primaryColor,
                        secondaryColor
                    ),
                    center = Offset(center.x - maxR * 0.06f, center.y - maxR * 0.06f),
                    radius = maxR * 0.24f
                ),
                radius = maxR * 0.20f,
                center = center
            )

            rotate(degrees = -26f, pivot = center) {
                val rx = maxR * 0.72f
                val ry = maxR * 0.32f
                drawOval(
                    color = primaryColor.copy(alpha = 0.32f),
                    topLeft = Offset(center.x - rx, center.y - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                )
                for (tail in 3 downTo 0) {
                    val rad = (innerAngle - tail * 14f) * (PI / 180.0)
                    val px = center.x + (rx * cos(rad)).toFloat()
                    val py = center.y + (ry * sin(rad)).toFloat()
                    val alpha = if (tail == 0) 1f else (0.55f - tail * 0.14f).coerceAtLeast(0.1f)
                    val dotR = if (tail == 0) maxR * 0.075f else maxR * (0.055f - tail * 0.01f)
                    drawCircle(
                        color = primaryColor.copy(alpha = alpha),
                        radius = dotR,
                        center = Offset(px, py)
                    )
                }
            }

            rotate(degrees = 32f, pivot = center) {
                val rx = maxR * 0.90f
                val ry = maxR * 0.44f
                drawOval(
                    color = tertiaryColor.copy(alpha = 0.26f),
                    topLeft = Offset(center.x - rx, center.y - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(width = 1.25.dp.toPx(), cap = StrokeCap.Round)
                )
                for (tail in 3 downTo 0) {
                    val rad = (outerAngle + tail * 12f) * (PI / 180.0)
                    val px = center.x + (rx * cos(rad)).toFloat()
                    val py = center.y + (ry * sin(rad)).toFloat()
                    val alpha = if (tail == 0) 0.95f else (0.50f - tail * 0.12f).coerceAtLeast(0.1f)
                    val dotR = if (tail == 0) maxR * 0.065f else maxR * (0.048f - tail * 0.008f)
                    drawCircle(
                        color = tertiaryColor.copy(alpha = alpha),
                        radius = dotR,
                        center = Offset(px, py)
                    )
                }
            }
        }
        if (!label.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun PulsingBeaconDot(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 8.dp,
    pulsing: Boolean = true
) {
    val infiniteTransition = rememberInfiniteTransition(label = "beacon_pulse")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "beacon_progress"
    )

    Canvas(modifier = modifier.size(size * 2.2f)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val coreRadius = size.toPx() / 2f
        if (pulsing) {
            val haloRadius = coreRadius + (this.size.minDimension / 2f - coreRadius) * pulseProgress
            val haloAlpha = (1f - pulseProgress) * 0.55f
            drawCircle(
                color = color.copy(alpha = haloAlpha),
                radius = haloRadius,
                center = center
            )
        }
        drawCircle(
            color = color,
            radius = coreRadius,
            center = center
        )
    }
}

@Composable
fun StarburstIconButton(
    isActive: Boolean,
    activeIcon: ImageVector,
    inactiveIcon: ImageVector,
    activeTint: Color,
    inactiveTint: Color,
    activeContainerColor: Color,
    inactiveContainerColor: Color,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 38.dp,
    iconSize: Dp = 20.dp
) {
    val scaleAnim = remember { Animatable(1f) }
    val burstAnim = remember { Animatable(0f) }
    var previousActive by remember { mutableStateOf(isActive) }

    LaunchedEffect(isActive) {
        if (!previousActive && isActive) {
            launch {
                scaleAnim.snapTo(1f)
                scaleAnim.animateTo(
                    targetValue = 1.28f,
                    animationSpec = spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessHigh)
                )
                scaleAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
                )
            }
            launch {
                burstAnim.snapTo(0.01f)
                burstAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                )
                burstAnim.snapTo(0f)
            }
        }
        previousActive = isActive
    }

    val containerColorState = animateColorAsState(
        targetValue = if (isActive) activeContainerColor else inactiveContainerColor,
        animationSpec = tween(durationMillis = 220),
        label = "starburst_container"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isActive) activeTint else inactiveTint,
        animationSpec = tween(durationMillis = 220),
        label = "starburst_tint"
    )

    Box(
        modifier = modifier
            .size(buttonSize)
            .semantics {
                this.contentDescription = contentDescription
            }
            .drawBehind {
                val c = Offset(size.width / 2f, size.height / 2f)
                val baseR = size.minDimension / 2f
                drawCircle(color = containerColorState.value, radius = baseR, center = c)
                val progress = burstAnim.value
                if (progress > 0f && progress < 1f) {
                    val alpha = (1f - progress) * 0.85f
                    val spread = baseR * (0.65f + progress * 0.75f)
                    for (i in 0 until 8) {
                        val angle = i * (PI / 4.0)
                        val px = c.x + (spread * cos(angle)).toFloat()
                        val py = c.y + (spread * sin(angle)).toFloat()
                        val dotRadius = if (i % 2 == 0) 2.4.dp.toPx() else 1.7.dp.toPx()
                        drawCircle(
                            color = activeTint.copy(alpha = alpha),
                            radius = dotRadius * (1f - progress * 0.45f),
                            center = Offset(px, py)
                        )
                    }
                }
            }
            .clip(CircleShape)
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isActive) activeIcon else inactiveIcon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    val s = scaleAnim.value
                    scaleX = s
                    scaleY = s
                }
        )
    }
}

private data class CountdownSplit(
    val days: Long,
    val hours: Long,
    val minutes: Long,
    val seconds: Long,
    val isPast: Boolean,
    val isUnknown: Boolean
)

@Composable
fun CosmicCountdownTicker(
    netMillis: Long,
    statusName: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val isInFlight = statusName.equals("In Flight", ignoreCase = true)
    if (isInFlight) {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(50),
            color = Color(0xFF0EA5E9).copy(alpha = 0.18f),
            border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = if (compact) 8.dp else 14.dp, vertical = if (compact) 4.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PulsingBeaconDot(color = Color(0xFF38BDF8), size = if (compact) 6.dp else 8.dp)
                Text(
                    text = "IN FLIGHT",
                    style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF38BDF8)
                )
            }
        }
        return
    }

    val statusLower = statusName.lowercase()
    val completedOutcome: Triple<String, String, Boolean>? = when {
        statusLower.contains("partial") -> Triple("Partial", "PARTIAL FAILURE", false)
        statusLower.contains("failure") -> Triple("Failed", "MISSION FAILURE", false)
        statusLower.contains("success") -> Triple("Launched", "LAUNCHED SUCCESSFULLY", true)
        else -> null
    }
    if (completedOutcome != null) {
        val (shortLabel, fullLabel, isSuccess) = completedOutcome
        val containerColor = if (isSuccess) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
        } else {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
        }
        val contentColor = if (isSuccess) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onErrorContainer
        }
        Surface(
            modifier = if (compact) modifier else modifier.fillMaxWidth(),
            shape = RoundedCornerShape(if (compact) 50 else 16),
            color = containerColor
        ) {
            Box(
                modifier = if (compact) {
                    Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 14.dp)
                },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (compact) shortLabel else fullLabel,
                    style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        return
    }

    val split by produceState(
        initialValue = computeCountdownSplit(netMillis, System.currentTimeMillis()),
        key1 = netMillis,
        key2 = compact
    ) {
        if (netMillis <= 0L) {
            value = CountdownSplit(0, 0, 0, 0, isPast = false, isUnknown = true)
            return@produceState
        }
        while (isActive) {
            val current = computeCountdownSplit(netMillis, System.currentTimeMillis())
            value = current
            if (current.isPast) break
            val interval = if (compact && current.days > 0L) 60_000L else 1_000L
            delay(interval)
        }
    }

    if (compact) {
        val text = when {
            split.isUnknown -> "TBD"
            split.isPast -> "Awaiting status"
            split.days > 0L -> String.format(java.util.Locale.US, "T- %dd %02dh", split.days, split.hours)
            split.hours > 0L -> String.format(java.util.Locale.US, "T- %02dh %02dm", split.hours, split.minutes)
            else -> String.format(java.util.Locale.US, "T- %02dm %02ds", split.minutes, split.seconds)
        }
        val isImminent = !split.isUnknown && !split.isPast && split.days == 0L && split.hours < 6L
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(50),
            color = if (isImminent) {
                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f)
            }
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.merge(
                    TextStyle(fontFeatureSettings = "tnum")
                ),
                fontWeight = FontWeight.Bold,
                color = if (isImminent) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    } else {
        when {
            split.isUnknown -> {
                Surface(
                    modifier = modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp, horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Launch date awaiting confirmation",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            split.isPast -> {
                Surface(
                    modifier = modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp, horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Liftoff window passed — awaiting confirmation",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
            else -> {
                Row(
                    modifier = modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (split.days > 0L) {
                        CountdownDigitTile(
                            value = String.format(java.util.Locale.US, "%02d", split.days),
                            unit = "DAYS",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    CountdownDigitTile(
                        value = String.format(java.util.Locale.US, "%02d", split.hours),
                        unit = "HRS",
                        modifier = Modifier.weight(1f)
                    )
                    CountdownDigitTile(
                        value = String.format(java.util.Locale.US, "%02d", split.minutes),
                        unit = "MIN",
                        modifier = Modifier.weight(1f)
                    )
                    CountdownDigitTile(
                        value = String.format(java.util.Locale.US, "%02d", split.seconds),
                        unit = "SEC",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CountdownDigitTile(
    value: String,
    unit: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedContent(
                targetState = value,
                transitionSpec = {
                    (slideInVertically(animationSpec = tween(220)) { -it / 2 } + fadeIn(tween(180)))
                        .togetherWith(slideOutVertically(animationSpec = tween(220)) { it / 2 } + fadeOut(tween(180)))
                },
                label = "countdown_digit_$unit"
            ) { target ->
                Text(
                    text = target,
                    style = MaterialTheme.typography.titleLarge.merge(
                        TextStyle(fontFeatureSettings = "tnum", letterSpacing = 0.5.sp)
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

private fun computeCountdownSplit(netMillis: Long, nowMillis: Long): CountdownSplit {
    if (netMillis <= 0L) {
        return CountdownSplit(0, 0, 0, 0, isPast = false, isUnknown = true)
    }
    val diff = netMillis - nowMillis
    if (diff <= 0L) {
        return CountdownSplit(0, 0, 0, 0, isPast = true, isUnknown = false)
    }
    val totalSeconds = diff / 1000L
    val days = totalSeconds / 86_400L
    val hours = (totalSeconds % 86_400L) / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    return CountdownSplit(days, hours, minutes, seconds, isPast = false, isUnknown = false)
}

@Composable
fun AnimatedRocketBadge(
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    val infiniteTransition = rememberInfiniteTransition(label = "rocket_hover")
    val hoverY by infiniteTransition.animateFloat(
        initialValue = -1.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rocket_hover_y"
    )
    val launchY = remember { Animatable(0f) }
    val scaleBoost = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()

    Box(
        modifier = modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                scope.launch {
                    launch {
                        launchY.snapTo(0f)
                        launchY.animateTo(-18f, tween(durationMillis = 190, easing = FastOutSlowInEasing))
                        launchY.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                    }
                    launch {
                        scaleBoost.snapTo(1f)
                        scaleBoost.animateTo(1.26f, tween(durationMillis = 190))
                        scaleBoost.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.RocketLaunch,
            contentDescription = "Launch Pad",
            tint = tint,
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer {
                    translationY = hoverY.dp.toPx() + launchY.value.dp.toPx()
                    val s = scaleBoost.value
                    scaleX = s
                    scaleY = s
                }
        )
    }
}
