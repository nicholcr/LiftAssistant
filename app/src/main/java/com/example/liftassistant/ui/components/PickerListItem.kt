package com.example.liftassistant.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow

/**
 * One choice in a picker (an exercise, a routine): a full-width row with a title and an optional
 * line underneath, such as the exercise's tags. Use instead of text buttons, which read as links.
 */
@Composable
fun PickerListItem(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    emphasized: Boolean = false
) {
    ListItem(
        headlineContent = {
            Text(
                text = title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = if (emphasized) MaterialTheme.colorScheme.primary else Color.Unspecified
            )
        },
        supportingContent = supportingText?.let {
            { Text(it, maxLines = 2, overflow = TextOverflow.Ellipsis) }
        },
        leadingContent = leadingContent,
        trailingContent = trailingContent,
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = modifier.clickable(onClick = onClick)
    )
}
