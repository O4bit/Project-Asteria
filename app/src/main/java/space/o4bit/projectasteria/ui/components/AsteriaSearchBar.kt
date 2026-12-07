package space.o4bit.projectasteria.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun AsteriaSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    searchContentDescription: String? = "Search",
    clearContentDescription: String = "Clear search",
    trailingContent: (@Composable RowScope.() -> Unit)? = null
) {
    val hasTrailing = value.isNotEmpty() || trailingContent != null
    val hazeState = LocalScreenHazeState.current
    val barShape = RoundedCornerShape(28.dp)
    val textField: @Composable (Modifier) -> Unit = { fieldModifier ->
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = searchContentDescription
                )
            },
            trailingIcon = if (hasTrailing) {
                {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = if (trailingContent != null) Modifier.padding(end = 4.dp) else Modifier
                    ) {
                        if (value.isNotEmpty()) {
                            IconButton(onClick = { onValueChange("") }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = clearContentDescription
                                )
                            }
                        }
                        trailingContent?.invoke(this)
                    }
                }
            } else {
                null
            },
            singleLine = true,
            maxLines = 1,
            shape = barShape,
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = if (hazeState != null) {
                    Color.Transparent
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f)
                },
                focusedContainerColor = if (hazeState != null) {
                    Color.Transparent
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.8f)
                },
                unfocusedBorderColor = if (hazeState != null) {
                    Color.Transparent
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                },
                focusedBorderColor = MaterialTheme.colorScheme.primary
            ),
            modifier = fieldModifier.fillMaxWidth()
        )
    }
    if (hazeState != null) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .asteriaFloatingGlass(
                    hazeState = hazeState,
                    shape = barShape,
                    shadowElevation = 6.dp
                )
        ) {
            textField(Modifier)
        }
    } else {
        textField(modifier)
    }
}
