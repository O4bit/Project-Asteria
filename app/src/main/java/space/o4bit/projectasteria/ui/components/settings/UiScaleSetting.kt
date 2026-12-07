package space.o4bit.projectasteria.ui.components.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import space.o4bit.projectasteria.ui.theme.withUiScale
import androidx.compose.ui.unit.dp
import space.o4bit.projectasteria.R
import space.o4bit.projectasteria.data.preferences.DEFAULT_UI_SCALE_PERCENT
import space.o4bit.projectasteria.data.preferences.MAX_UI_SCALE_PERCENT
import space.o4bit.projectasteria.data.preferences.MIN_UI_SCALE_PERCENT
import space.o4bit.projectasteria.data.preferences.UI_SCALE_STEP_PERCENT
import kotlin.math.roundToInt

@Composable
internal fun UiScaleSetting(
    currentScalePercent: Int,
    onApply: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingScale by rememberSaveable(currentScalePercent) { mutableIntStateOf(currentScalePercent) }
    val minScale = MIN_UI_SCALE_PERCENT.toFloat()
    val maxScale = MAX_UI_SCALE_PERCENT.toFloat()
    val previewing = pendingScale != currentScalePercent

    Column(
        modifier = modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.ui_scale_title), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(R.string.ui_scale_percentage, pendingScale), style = MaterialTheme.typography.labelLarge)
        }
        Slider(
            value = pendingScale.toFloat(),
            onValueChange = { pendingScale = it.roundToInt() },
            valueRange = minScale..maxScale,
            steps = (MAX_UI_SCALE_PERCENT - MIN_UI_SCALE_PERCENT) / UI_SCALE_STEP_PERCENT - 1,
            modifier = Modifier.fillMaxWidth()
        )
        if (previewing) {
            val density = LocalDensity.current
            val relativeScale = pendingScale.toFloat() / currentScalePercent
            val previewDensity = remember(density, relativeScale) {
                density.withUiScale(relativeScale)
            }
            CompositionLocalProvider(LocalDensity provides previewDensity) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().clearAndSetSemantics { }
                ) {
                    Text(
                        text = stringResource(R.string.ui_space_news),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }
        if (previewing || currentScalePercent != DEFAULT_UI_SCALE_PERCENT) {
            Row(modifier = Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = { pendingScale = DEFAULT_UI_SCALE_PERCENT },
                    enabled = pendingScale != DEFAULT_UI_SCALE_PERCENT
                ) {
                    Text(stringResource(R.string.ui_scale_reset))
                }
                FilledTonalButton(onClick = { onApply(pendingScale) }, enabled = previewing) {
                    Text(stringResource(R.string.ui_scale_apply))
                }
            }
        }
    }
}
