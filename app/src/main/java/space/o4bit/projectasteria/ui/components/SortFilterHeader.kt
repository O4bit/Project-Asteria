package space.o4bit.projectasteria.ui.components

import space.o4bit.projectasteria.ui.theme.asteriaOutline
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import space.o4bit.projectasteria.R
import space.o4bit.projectasteria.data.model.SortDirection

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SortFilterHeader(
    sortLabel: String,
    sortDirection: SortDirection,
    onOpenSortSheet: () -> Unit,
    onToggleDirection: () -> Unit,
    modifier: Modifier = Modifier,
    hazardousFilterSelected: Boolean? = null,
    onToggleHazardousFilter: (() -> Unit)? = null
) {
    val hazeState = LocalScreenHazeState.current
    val headerShape = RoundedCornerShape(50)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .then(
                if (hazeState != null) {
                    Modifier.asteriaFloatingGlass(
                        hazeState = hazeState,
                        shape = headerShape,
                        shadowElevation = 6.dp
                    )
                } else {
                    Modifier
                }
            ),
        shape = headerShape,
        color = if (hazeState != null) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow,
        border = if (hazeState != null) null else BorderStroke(
            0.8.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        tonalElevation = if (hazeState != null) 0.dp else 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsteriaFilterChip(
                    selected = true,
                    onClick = onOpenSortSheet,
                    label = stringResource(R.string.ui_sort_selection, sortLabel),
                    leadingIcon = Icons.AutoMirrored.Filled.Sort
                )
                if (hazardousFilterSelected != null && onToggleHazardousFilter != null) {
                    AsteriaFilterChip(
                        selected = hazardousFilterSelected,
                        onClick = onToggleHazardousFilter,
                        label = "Hazardous",
                        leadingIcon = Icons.Default.Warning,
                        leadingIconTint = if (hazardousFilterSelected) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
            AsteriaSortDirectionButton(
                isAscending = sortDirection == SortDirection.ASCENDING,
                onClick = onToggleDirection
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> SortOptionBottomSheet(
    options: List<T>,
    selectedOption: T,
    getOptionLabel: @Composable (T) -> String,
    onOptionSelected: (T) -> Unit,
    onDismissRequest: () -> Unit,
    getOptionIcon: ((T) -> ImageVector)? = null
) {
    AsteriaChoiceSheet(title = stringResource(R.string.ui_sort_by), onDismissRequest = onDismissRequest) {
        LazyColumn(
            modifier = Modifier.weight(1f, fill = false).selectableGroup(),
            contentPadding = PaddingValues(bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            itemsIndexed(options, contentType = { _, _ -> "sort-option" }) { index, option ->
                AsteriaChoiceRow(
                    title = getOptionLabel(option),
                    selected = option == selectedOption,
                    icon = getOptionIcon?.invoke(option),
                    first = index == 0,
                    last = index == options.lastIndex,
                    onClick = {
                        onOptionSelected(option)
                        onDismissRequest()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AsteriaChoiceSheet(
    title: String,
    onDismissRequest: () -> Unit,
    sheetGesturesEnabled: Boolean = true,
    headerAction: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        sheetGesturesEnabled = sheetGesturesEnabled,
        scrimColor = colors.scrim.copy(alpha = 0.42f),
        containerColor = Color.Transparent,
        contentColor = colors.onSurface,
        dragHandle = null
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = colors.surfaceContainerHigh,
            contentColor = colors.onSurface,
            border = asteriaOutline(colors.outlineVariant.copy(alpha = 0.58f)),
            shadowElevation = 8.dp,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    headerAction()
                    FilledTonalIconButton(onClick = onDismissRequest) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.ui_close))
                    }
                }
                content()
            }
        }
    }
}

@Composable
internal fun AsteriaChoiceRow(
    title: String,
    selected: Boolean,
    first: Boolean,
    last: Boolean,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    description: String? = null,
    supportingLabel: String? = null
) {
    val colors = MaterialTheme.colorScheme
    val foreground = if (selected) colors.onPrimaryContainer else colors.onSurface
    val secondary = if (selected) foreground else colors.onSurfaceVariant
    val upperCorner = if (first) 16.dp else 4.dp
    val lowerCorner = if (last) 16.dp else 4.dp
    val shape = RoundedCornerShape(
        topStart = upperCorner,
        topEnd = upperCorner,
        bottomStart = lowerCorner,
        bottomEnd = lowerCorner
    )
    Surface(
        shape = shape,
        color = if (selected) colors.primaryContainer else colors.surfaceContainer,
        contentColor = foreground,
        border = BorderStroke(1.dp, if (selected) colors.primary else colors.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp), tint = secondary)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                if (description != null) Text(description, style = MaterialTheme.typography.bodyMedium, color = secondary)
                if (supportingLabel != null) Text(supportingLabel, style = MaterialTheme.typography.labelMedium, color = secondary)
            }
            RadioButton(
                selected = selected,
                onClick = null,
                colors = RadioButtonDefaults.colors(selectedColor = foreground, unselectedColor = secondary)
            )
        }
    }
}
