package space.o4bit.projectasteria.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import space.o4bit.projectasteria.AsteriaApplication
import space.o4bit.projectasteria.analytics.AnalyticsEvents
import space.o4bit.projectasteria.analytics.AnalyticsParams
import space.o4bit.projectasteria.analytics.AnalyticsScreens
import space.o4bit.projectasteria.data.model.satellite.SatelliteCatalog
import space.o4bit.projectasteria.data.model.satellite.SatelliteCategory
import space.o4bit.projectasteria.data.repository.SatelliteRepository
import space.o4bit.projectasteria.ui.components.AsteriaBackButton
import space.o4bit.projectasteria.ui.components.AsteriaFilterChip
import space.o4bit.projectasteria.ui.components.AsteriaFloatingChromeScaffold
import space.o4bit.projectasteria.ui.components.AsteriaHeader
import space.o4bit.projectasteria.ui.components.AsteriaSearchBar
import space.o4bit.projectasteria.ui.components.AsteriaTopBarTitle
import space.o4bit.projectasteria.ui.components.settings.AsteriaSettingsDivider
import space.o4bit.projectasteria.ui.components.settings.GlassButton
import space.o4bit.projectasteria.ui.components.settings.SectionCard
import space.o4bit.projectasteria.ui.components.settings.SectionTitle
import space.o4bit.projectasteria.ui.components.settings.SettingsBottomPillDock
import space.o4bit.projectasteria.ui.theme.ThemedApp

class SatelliteWidgetConfigActivity : ComponentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        super.onCreate(savedInstanceState)
        if (resources.configuration.smallestScreenWidthDp < 600) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        val cancelResult = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        setResult(Activity.RESULT_CANCELED, cancelResult)

        val app = applicationContext as AsteriaApplication

        setContent {
            ThemedApp {
                SatelliteWidgetConfigScreen(
                    app = app,
                    appWidgetId = appWidgetId,
                    onSaveComplete = {
                        val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        setResult(Activity.RESULT_OK, resultValue)
                        finish()
                    },
                    onCancel = {
                        finish()
                    }
                )
            }
        }
    }
}

private data class SatelliteOptionItem(
    val noradId: Int,
    val displayName: String,
    val category: SatelliteCategory,
    val agency: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SatelliteWidgetConfigScreen(
    app: AsteriaApplication,
    appWidgetId: Int,
    onSaveComplete: () -> Unit,
    onCancel: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val dao = remember { app.database.satelliteElementDao() }
    val repository = remember { SatelliteRepository(dao) }
    val dbElements by repository.elements.collectAsStateWithLifecycle(initialValue = emptyList())
    val fallbackElements = remember { SatelliteCatalog.fallbackElements() }
    val sourceElements = if (dbElements.isNotEmpty()) dbElements else fallbackElements

    var selectedNoradId by remember {
        mutableIntStateOf(SatelliteWidgetPreferences.getSatelliteNoradId(app, appWidgetId))
    }
    var selectedCategory by remember { mutableStateOf<SatelliteCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var isRefreshing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        app.analyticsTracker.logScreenView(AnalyticsScreens.WIDGET_SATELLITE_CONFIG)
        repository.ensureSeeded()
        isRefreshing = true
        try {
            repository.refreshIfStale(force = false)
        } catch (_: Exception) {
        } finally {
            isRefreshing = false
        }
    }

    val options = remember(sourceElements) {
        sourceElements.map { entity ->
            val category = SatelliteCategory.fromId(entity.category)
            val meta = SatelliteCatalog.metadataFor(entity.noradId, entity.name, category)
            SatelliteOptionItem(
                noradId = entity.noradId,
                displayName = meta.displayName,
                category = meta.category,
                agency = meta.agency
            )
        }
    }

    val filteredOptions = remember(options, selectedCategory, searchQuery) {
        val query = searchQuery.trim().lowercase()
        options.filter { item ->
            val categoryMatches = selectedCategory == null || item.category == selectedCategory
            val queryMatches = query.isEmpty() ||
                item.displayName.lowercase().contains(query) ||
                item.agency.lowercase().contains(query) ||
                item.noradId.toString().contains(query)
            categoryMatches && queryMatches
        }
    }

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val selectedOption = remember(options, selectedNoradId) {
        options.firstOrNull { it.noradId == selectedNoradId }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        AsteriaFloatingChromeScaffold(
            topBar = { backdrop ->
                AsteriaHeader(
                    title = { AsteriaTopBarTitle(text = "Satellite Widget") },
                    navigationIcon = { AsteriaBackButton(onCancel) },
                    backdrop = backdrop,
                    actions = {
                        IconButton(
                            onClick = {
                                if (!isRefreshing) {
                                    scope.launch {
                                        isRefreshing = true
                                        try {
                                            repository.refreshIfStale(force = true)
                                        } catch (_: Exception) {
                                        } finally {
                                            isRefreshing = false
                                        }
                                    }
                                }
                            }
                        ) {
                            if (isRefreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Refresh satellite catalog"
                                )
                            }
                        }
                    }
                )
            },
            floatingControls = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                        AsteriaSearchBar(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = "Search satellites or NORAD ID...",
                            searchContentDescription = null,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            item(key = "cat_all") {
                                AsteriaFilterChip(
                                    selected = selectedCategory == null,
                                    onClick = { selectedCategory = null },
                                    label = "All (${options.size})"
                                )
                            }
                            items(SatelliteCategory.entries, key = { it.id }) { category ->
                                AsteriaFilterChip(
                                    selected = selectedCategory == category,
                                    onClick = { selectedCategory = category },
                                    label = category.label
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = innerPadding.calculateTopPadding() + 8.dp,
                        bottom = navBarBottom + 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "sat_list") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionTitle(
                                title = "Tracked Satellite (${filteredOptions.size})",
                                icon = Icons.Default.Search
                            )
                            if (filteredOptions.isEmpty()) {
                                SectionCard {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "No matching satellites found",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            } else {
                                SectionCard {
                                    filteredOptions.forEachIndexed { index, item ->
                                        if (index > 0) {
                                            AsteriaSettingsDivider()
                                        }
                                        val isSelected = item.noradId == selectedNoradId
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { selectedNoradId = item.noradId }
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RadioButton(
                                                selected = isSelected,
                                                onClick = { selectedNoradId = item.noradId }
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.displayName,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${item.category.label} • ${item.agency} • NORAD ${item.noradId}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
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

        SettingsBottomPillDock(
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            GlassButton(
                onClick = {
                    SatelliteWidgetPreferences.setSatelliteNoradId(app, appWidgetId, selectedNoradId)
                    IssAppWidgetProvider.updateWidgetById(app, appWidgetId)
                    app.analyticsTracker.logEvent(
                        AnalyticsEvents.WIDGET_CONFIGURED,
                        mapOf(
                            AnalyticsParams.WIDGET_TYPE to "satellite",
                            AnalyticsParams.NORAD_ID to selectedNoradId.toString()
                        )
                    )
                    onSaveComplete()
                },
                isSelected = true,
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (selectedOption != null) {
                            "Track ${selectedOption.displayName}"
                        } else {
                            "Save"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
