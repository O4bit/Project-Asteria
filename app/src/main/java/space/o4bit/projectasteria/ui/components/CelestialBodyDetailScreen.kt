package space.o4bit.projectasteria.ui.components
import androidx.compose.ui.res.stringResource
import space.o4bit.projectasteria.R

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import space.o4bit.projectasteria.data.local.CelestialBodyEntity
import space.o4bit.projectasteria.data.model.solarsystem.CelestialBodyImageProvider
import space.o4bit.projectasteria.data.repository.SolarSystemRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CelestialBodyDetailScreen(
    bodyId: String,
    repository: SolarSystemRepository,
    onBackClick: () -> Unit
) {
    val loadState by produceState<Pair<Boolean, CelestialBodyEntity?>>(initialValue = Pair(true, null), bodyId) {
        val loaded = repository.getBodyById(bodyId)
        value = Pair(false, loaded)
    }
    val isLoading = loadState.first
    val celestialBody = loadState.second

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            AsteriaHeader(
                title = {
                    AsteriaTopBarTitle(text = celestialBody?.englishName ?: stringResource(R.string.ui_celestial_object))
                },
                navigationIcon = {
                    AsteriaBackButton(onClick = onBackClick)
                }
            )
        }
    ) { paddingValues ->
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                AsteriaLoadingIndicator(
                    label = "Loading celestial object..."
                )
            }
        } else if (celestialBody == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Text(
                        text = "Celestial object not found",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    androidx.compose.material3.OutlinedButton(onClick = onBackClick) {
                        Text("Go Back")
                    }
                }
            }
        } else {
            val body = celestialBody
            val configuration = LocalConfiguration.current
            val isTablet = configuration.smallestScreenWidthDp >= 600
            val isDeepSky = body.bodyType.equals("Deep Sky", ignoreCase = true) || body.bodyType.equals("Deep Sky Object", ignoreCase = true)
            val isHostStar = body.bodyType.equals("Star", ignoreCase = true)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .consumeWindowInsets(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (isTablet) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            CelestialHeroCard(body = body)
                            CelestialOverviewCard(body = body)
                            CelestialDiscoveryCard(body = body)
                        }
                        Column(
                            modifier = Modifier.weight(1.15f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            CelestialPhysicalCard(body = body)
                            CelestialOrbitalCard(body = body, isDeepSky = isDeepSky)
                            CelestialMoonsCard(body = body, isHostStar = isHostStar, isDeepSky = isDeepSky)
                        }
                    }
                } else {
                    CelestialHeroCard(body = body)
                    CelestialOverviewCard(body = body)
                    CelestialPhysicalCard(body = body)
                    CelestialOrbitalCard(body = body, isDeepSky = isDeepSky)
                    CelestialDiscoveryCard(body = body)
                    CelestialMoonsCard(body = body, isHostStar = isHostStar, isDeepSky = isDeepSky)
                }
            }
        }
    }
}

@Composable
private fun CelestialHeroCard(body: CelestialBodyEntity) {
    val directPhotoUrl = remember(body.id, body.englishName) {
        CelestialBodyImageProvider.resolveDirectPhotoUrl(body)
    }
    var preferProcedural by remember(body.id) { mutableStateOf(false) }
    var showFullscreenPhoto by remember(body.id) { mutableStateOf(false) }
    val cardContainerColor = MaterialTheme.colorScheme.surfaceContainer

    if (showFullscreenPhoto && directPhotoUrl != null) {
        FullscreenImageDialog(
            imageUrl = directPhotoUrl,
            title = body.englishName,
            subtitle = body.bodyType,
            onDismiss = { showFullscreenPhoto = false }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = cardContainerColor
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(228.dp)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .then(
                        if (directPhotoUrl != null && !preferProcedural) {
                            Modifier.clickable { showFullscreenPhoto = true }
                        } else {
                            Modifier
                        }
                    )
            ) {
                CelestialBodyVisual(
                    body = body,
                    preferProceduralOnly = preferProcedural,
                    animate = true,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    cardContainerColor.copy(alpha = 0.78f),
                                    cardContainerColor
                                )
                            )
                        )
                )
                if (directPhotoUrl != null) {
                    Surface(
                        onClick = { preferProcedural = !preferProcedural },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = if (preferProcedural) "Show Photo" else "Simulated View",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    if (!preferProcedural) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.55f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                                .size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Fullscreen,
                                    contentDescription = "Expand photo",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 8.dp, bottom = 20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = body.englishName,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (body.name.isNotBlank() && !body.name.equals(body.englishName, ignoreCase = true)) {
                            Text(
                                text = body.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (body.alternativeName.isNotBlank()) {
                            Text(
                                text = "Designation: ${body.alternativeName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                    Surface(
                        color = when (body.bodyType.lowercase()) {
                            "planet" -> MaterialTheme.colorScheme.primaryContainer
                            "dwarf planet" -> MaterialTheme.colorScheme.secondaryContainer
                            "moon" -> MaterialTheme.colorScheme.tertiaryContainer
                            "star" -> MaterialTheme.colorScheme.errorContainer
                            "exoplanet" -> MaterialTheme.colorScheme.secondaryContainer
                            "deep sky", "deep sky object" -> MaterialTheme.colorScheme.tertiaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = body.bodyType,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = when (body.bodyType.lowercase()) {
                                "planet" -> MaterialTheme.colorScheme.onPrimaryContainer
                                "dwarf planet" -> MaterialTheme.colorScheme.onSecondaryContainer
                                "moon" -> MaterialTheme.colorScheme.onTertiaryContainer
                                "star" -> MaterialTheme.colorScheme.onErrorContainer
                                "exoplanet" -> MaterialTheme.colorScheme.onSecondaryContainer
                                "deep sky", "deep sky object" -> MaterialTheme.colorScheme.onTertiaryContainer
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                if (body.constellation.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Constellation: ${body.constellation}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (!body.aroundPlanetName.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (body.bodyType.equals("Exoplanet", ignoreCase = true)) "Host Star: ${body.aroundPlanetName}" else "Natural satellite orbiting ${body.aroundPlanetName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun CelestialOverviewCard(body: CelestialBodyEntity) {
    if (body.description.isNotBlank()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = asteriaCardColors(),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Overview",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text(
                    text = body.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun CelestialPhysicalCard(body: CelestialBodyEntity) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = asteriaCardColors(),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Physical Characteristics",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            if (body.spectralType.isNotBlank()) {
                DetailRow(label = "Spectral Class", value = body.spectralType)
            }
            if (body.distanceLightYears > 0.0) {
                val distFormatted = if (body.distanceLightYears >= 1000.0) "%,.0f light-years".format(body.distanceLightYears) else "%.3f light-years".format(body.distanceLightYears)
                DetailRow(label = "Distance from Earth", value = distFormatted)
            }
            if (body.meanRadius > 0.0 && body.meanRadius < 1e12) {
                DetailRow(label = "Mean Radius", value = "${formatValue(body.meanRadius)} km")
            }
            if (body.equaRadius > 0.0 && body.equaRadius < 1e12) {
                DetailRow(label = "Equatorial Radius", value = "${formatValue(body.equaRadius)} km")
            }
            if (body.polarRadius > 0.0 && body.polarRadius < 1e12) {
                DetailRow(label = "Polar Radius", value = "${formatValue(body.polarRadius)} km")
            }
            if (body.massValue != null && body.massExponent != null) {
                DetailRow(label = "Mass", value = "${body.massValue} × 10^${body.massExponent} kg")
            }
            if (body.density > 0.0) {
                DetailRow(label = "Density", value = "${body.density} g/cm³")
            }
            if (body.gravity > 0.0) {
                DetailRow(label = "Surface Gravity", value = "${body.gravity} m/s²")
            }
            if (body.escape > 0.0) {
                DetailRow(label = "Escape Velocity", value = "${formatValue(body.escape)} m/s")
            }
            if (body.flattening > 0.0) {
                DetailRow(label = "Flattening Factor", value = "${body.flattening}")
            }
            if (body.dimension.isNotBlank()) {
                DetailRow(label = "Dimensions", value = body.dimension)
            }
            if (body.avgTemp > 0.0) {
                val celsius = body.avgTemp - 273.15
                DetailRow(label = "Mean Temperature", value = "${body.avgTemp} K (${"%.1f".format(celsius)} °C)")
            }
        }
    }
}

@Composable
private fun CelestialOrbitalCard(body: CelestialBodyEntity, isDeepSky: Boolean) {
    val hasOrbitalData = body.semimajorAxis > 0.0 || body.perihelion > 0.0 || body.aphelion > 0.0 ||
        body.eccentricity > 0.0 || body.inclination > 0.0 || body.axialTilt != 0.0 ||
        body.sideralOrbit != 0.0 || body.sideralRotation != 0.0
    if (hasOrbitalData) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = asteriaCardColors(),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isDeepSky) "Spatial Orientation & Kinematics" else "Orbital Mechanics",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                if (body.semimajorAxis > 0.0) {
                    val au = body.semimajorAxis / 149597870.7
                    DetailRow(label = "Semi-major Axis", value = "${formatValue(body.semimajorAxis)} km (${"%.3f".format(au)} AU)")
                }
                if (body.perihelion > 0.0) {
                    DetailRow(label = "Perihelion", value = "${formatValue(body.perihelion)} km")
                }
                if (body.aphelion > 0.0) {
                    DetailRow(label = "Aphelion", value = "${formatValue(body.aphelion)} km")
                }
                if (body.eccentricity > 0.0) {
                    DetailRow(label = "Eccentricity", value = "${body.eccentricity}")
                }
                if (body.inclination > 0.0) {
                    val inclLabel = if (isDeepSky) "Galactic Disk Inclination" else "Orbital Inclination"
                    DetailRow(label = inclLabel, value = "${body.inclination}°")
                }
                if (body.axialTilt != 0.0) {
                    DetailRow(label = "Axial Tilt", value = "${body.axialTilt}°")
                }
                if (body.sideralOrbit != 0.0) {
                    val days = body.sideralOrbit
                    val orbitFormatted = if (kotlin.math.abs(days) >= 365.25) {
                        "${"%.2f".format(days / 365.256)} Earth years (${formatValue(days)} days)"
                    } else {
                        "${formatValue(days)} days"
                    }
                    DetailRow(label = "Sidereal Orbit Period", value = orbitFormatted)
                }
                if (body.sideralRotation != 0.0) {
                    DetailRow(label = "Rotation Period", value = "${formatValue(body.sideralRotation)} hours")
                }
            }
        }
    }
}

@Composable
private fun CelestialDiscoveryCard(body: CelestialBodyEntity) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = asteriaCardColors(),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Discovery & History",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            if (body.constellation.isNotBlank()) {
                DetailRow(label = "Constellation", value = body.constellation)
            }
            DetailRow(
                label = "Discovered By",
                value = if (body.discoveredBy.isNotBlank()) body.discoveredBy else "Known since antiquity"
            )
            DetailRow(
                label = "Discovery Date",
                value = if (body.discoveryDate.isNotBlank()) body.discoveryDate else "Prehistoric antiquity"
            )
            DetailRow(label = "Classification", value = body.bodyType)
            if (body.isPlanet) {
                DetailRow(label = "Major Planet Status", value = "Yes (IAU Recognized)")
            }
        }
    }
}

@Composable
private fun CelestialMoonsCard(body: CelestialBodyEntity, isHostStar: Boolean, isDeepSky: Boolean) {
    if (body.moonCount > 0) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = asteriaCardColors(),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val sectionTitle = when {
                    isHostStar -> "Planetary System"
                    isDeepSky -> "Satellites & Member Objects"
                    else -> "Moons & Satellites"
                }
                Text(
                    text = sectionTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                val countLabel = when {
                    isHostStar -> "Known Orbiting Planets"
                    isDeepSky -> "Prominent Members / Satellites"
                    else -> "Total Known Satellites"
                }
                DetailRow(
                    label = countLabel,
                    value = "${body.moonCount}"
                )
                if (body.moonsSummary.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    val summaryLabel = when {
                        isHostStar -> "Confirmed Planets"
                        isDeepSky -> "Notable Members / Satellites"
                        else -> "Notable Moons"
                    }
                    Text(
                        text = summaryLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = body.moonsSummary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun formatValue(value: Double): String {
    return if (kotlin.math.abs(value) >= 1000.0) {
        "%,.0f".format(value)
    } else {
        "%.2f".format(value)
    }
}
