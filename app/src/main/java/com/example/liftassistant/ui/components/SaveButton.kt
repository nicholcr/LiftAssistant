package com.example.liftassistant.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.liftassistant.R
import com.example.liftassistant.ui.theme.Spacing

/** Save for a form's top bar, so it is always in reach however long the form is. */
@Composable
fun SaveButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.padding(end = Spacing.small)
    ) {
        Text(stringResource(R.string.save))
    }
}
