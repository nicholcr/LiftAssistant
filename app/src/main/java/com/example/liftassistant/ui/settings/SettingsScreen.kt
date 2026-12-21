package com.example.liftassistant.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.liftassistant.LiftAssistantTopAppBar
import com.example.liftassistant.R
import com.example.liftassistant.settings.ColorSchemeChoice
import com.example.liftassistant.settings.Settings
import com.example.liftassistant.settings.ThemeMode
import com.example.liftassistant.ui.AppViewModelProvider
import com.example.liftassistant.ui.navigation.NavigationDestination
import com.example.liftassistant.ui.theme.AppPalette
import com.example.liftassistant.ui.theme.Spacing
import com.example.liftassistant.ui.theme.supportsWallpaperColors

object SettingsDestination : NavigationDestination {
    override val route = "settings"
    override val titleRes = R.string.settings
}

@Composable
fun SettingsScreen(
    onNavigateUp: () -> Unit,
    navigateToLongWorkouts: () -> Unit,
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
            onRemindOpenWorkoutChange = viewModel::setRemindOpenWorkout,
            onLongWorkoutsClick = navigateToLongWorkouts,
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
    onRemindOpenWorkoutChange: (Boolean) -> Unit = {},
    onLongWorkoutsClick: () -> Unit = {},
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
        ListItem(
            headlineContent = { Text(stringResource(R.string.settings_remind_open_workout)) },
            supportingContent = { Text(stringResource(R.string.settings_remind_open_workout_description)) },
            trailingContent = { Switch(checked = settings.remindOpenWorkout, onCheckedChange = null) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            modifier = Modifier.toggleable(
                value = settings.remindOpenWorkout,
                role = Role.Switch,
                onValueChange = onRemindOpenWorkoutChange
            )
        )

        SectionHeader(stringResource(R.string.settings_section_data))
        ListItem(
            headlineContent = { Text(stringResource(R.string.long_workouts_title)) },
            supportingContent = { Text(stringResource(R.string.settings_long_workouts_description)) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            modifier = Modifier.clickable(onClick = onLongWorkoutsClick)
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
            PaletteGrid(
                selected = settings.colorScheme,
                onSelect = onColorSchemeChange,
                modifier = Modifier.padding(horizontal = Spacing.medium, vertical = Spacing.small)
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

/** The app's palettes as two columns of tiles, each previewed in the current light or dark mode. */
@Composable
private fun PaletteGrid(
    selected: ColorSchemeChoice,
    onSelect: (ColorSchemeChoice) -> Unit,
    modifier: Modifier = Modifier
) {
    val darkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        AppPalette.entries.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
                row.forEach { palette ->
                    PaletteTile(
                        palette = palette,
                        darkTheme = darkTheme,
                        selected = selected == palette.choice,
                        onClick = { onSelect(palette.choice) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** A palette's name and colors on its own background: a small preview of the app in it. */
@Composable
private fun PaletteTile(
    palette: AppPalette,
    darkTheme: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = palette.colors(darkTheme)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = scheme.surface,
        border = if (selected) BorderStroke(3.dp, MaterialTheme.colorScheme.primary)
        else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
            modifier = Modifier.padding(Spacing.listGap)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(palette.nameRes),
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Surface(
                shape = MaterialTheme.shapes.small,
                color = scheme.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(Spacing.small)
                ) {
                    palette.swatches.forEach { color ->
                        Surface(
                            shape = CircleShape,
                            color = color,
                            border = BorderStroke(1.dp, scheme.outlineVariant),
                            modifier = Modifier.size(16.dp)
                        ) { Box(Modifier) }
                    }
                    Spacer(Modifier.weight(1f))
                    Surface(
                        shape = CircleShape,
                        color = scheme.primary,
                        modifier = Modifier.size(width = 28.dp, height = 16.dp)
                    ) { Box(Modifier) }
                }
            }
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
    enabled: Boolean = true
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(description) },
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
