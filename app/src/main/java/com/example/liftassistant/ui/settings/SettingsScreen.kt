package com.example.liftassistant.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.liftassistant.LiftAssistantTopAppBar
import com.example.liftassistant.R
import com.example.liftassistant.settings.ColorSchemeChoice
import com.example.liftassistant.settings.Settings
import com.example.liftassistant.settings.ThemeMode
import com.example.liftassistant.ui.AppViewModelProvider
import com.example.liftassistant.ui.navigation.NavigationDestination
import com.example.liftassistant.ui.theme.Cream
import com.example.liftassistant.ui.theme.Gold
import com.example.liftassistant.ui.theme.Midnight
import com.example.liftassistant.ui.theme.Navy
import com.example.liftassistant.ui.theme.Spacing
import com.example.liftassistant.ui.theme.supportsWallpaperColors

object SettingsDestination : NavigationDestination {
    override val route = "settings"
    override val titleRes = R.string.settings
}

@Composable
fun SettingsScreen(
    onNavigateUp: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val settings by viewModel.settings.collectAsState()
    Scaffold(
        topBar = {
            LiftAssistantTopAppBar(
                title = stringResource(SettingsDestination.titleRes),
                canNavigateBack = true,
                navigateUp = onNavigateUp
            )
        }
    ) { padding ->
        SettingsContent(
            settings = settings,
            onAutoStartRestTimerChange = viewModel::setAutoStartRestTimer,
            onThemeModeChange = viewModel::setThemeMode,
            onColorSchemeChange = viewModel::setColorScheme,
            contentPadding = padding
        )
    }
}

@Composable
internal fun SettingsContent(
    settings: Settings,
    onAutoStartRestTimerChange: (Boolean) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onColorSchemeChange: (ColorSchemeChoice) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    wallpaperColorsAvailable: Boolean = supportsWallpaperColors
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(bottom = Spacing.large)
    ) {
        SectionHeader(stringResource(R.string.settings_section_workout))
        ListItem(
            headlineContent = { Text(stringResource(R.string.settings_auto_rest_timer)) },
            supportingContent = { Text(stringResource(R.string.settings_auto_rest_timer_description)) },
            trailingContent = { Switch(checked = settings.autoStartRestTimer, onCheckedChange = null) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            modifier = Modifier.toggleable(
                value = settings.autoStartRestTimer,
                role = Role.Switch,
                onValueChange = onAutoStartRestTimerChange
            )
        )

        SectionHeader(stringResource(R.string.settings_section_appearance))
        Text(
            text = stringResource(R.string.settings_theme),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(horizontal = Spacing.medium, vertical = Spacing.small)
        )
        val modes = listOf(
            ThemeMode.SYSTEM to R.string.settings_theme_system,
            ThemeMode.LIGHT to R.string.settings_theme_light,
            ThemeMode.DARK to R.string.settings_theme_dark
        )
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.medium)
        ) {
            modes.forEachIndexed { index, (mode, label) ->
                SegmentedButton(
                    selected = settings.themeMode == mode,
                    onClick = { onThemeModeChange(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index, modes.size)
                ) {
                    Text(stringResource(label))
                }
            }
        }

        Text(
            text = stringResource(R.string.settings_colors),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = Spacing.medium, end = Spacing.medium, top = Spacing.large, bottom = Spacing.extraSmall)
        )
        Column(Modifier.selectableGroup()) {
            ColorChoiceRow(
                title = stringResource(R.string.settings_colors_brand),
                description = stringResource(R.string.settings_colors_brand_description),
                selected = settings.colorScheme == ColorSchemeChoice.BRAND,
                onClick = { onColorSchemeChange(ColorSchemeChoice.BRAND) },
                swatches = listOf(Midnight, Navy, Gold, Cream)
            )
            ColorChoiceRow(
                title = stringResource(R.string.settings_colors_wallpaper),
                description = stringResource(
                    if (wallpaperColorsAvailable) R.string.settings_colors_wallpaper_description
                    else R.string.settings_colors_wallpaper_unavailable
                ),
                selected = settings.colorScheme == ColorSchemeChoice.WALLPAPER,
                enabled = wallpaperColorsAvailable,
                onClick = { onColorSchemeChange(ColorSchemeChoice.WALLPAPER) }
            )
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = Spacing.medium, end = Spacing.medium, top = Spacing.large, bottom = Spacing.small)
    )
}

@Composable
private fun ColorChoiceRow(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
    swatches: List<Color> = emptyList()
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
                Text(description)
                if (swatches.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.extraSmall)) {
                        swatches.forEach { color ->
                            Surface(
                                shape = CircleShape,
                                color = color,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.size(20.dp)
                            ) { Box(Modifier) }
                        }
                    }
                }
            }
        },
        leadingContent = { RadioButton(selected = selected, onClick = null, enabled = enabled) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.selectable(
            selected = selected,
            enabled = enabled,
            role = Role.RadioButton,
            onClick = onClick
        )
    )
}
