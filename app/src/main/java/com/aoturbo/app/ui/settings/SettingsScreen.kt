package com.aoturbo.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aoturbo.app.R
import com.aoturbo.app.core.thermal.ThermalSnapshot
import com.aoturbo.app.domain.model.AppSettings
import com.aoturbo.app.domain.model.CompileMode
import com.aoturbo.app.domain.model.ThemeChoice
import com.aoturbo.app.ui.components.ChoiceRow
import com.aoturbo.app.ui.components.FactRow
import com.aoturbo.app.ui.components.LinkRow
import com.aoturbo.app.ui.components.Page
import com.aoturbo.app.ui.components.RowGroup
import com.aoturbo.app.ui.components.SectionTitle
import com.aoturbo.app.ui.components.SwitchRow
import com.aoturbo.app.ui.components.temperature
import com.aoturbo.app.ui.theme.AOTurboTheme
import com.aoturbo.app.ui.theme.Shapes
import com.aoturbo.app.ui.theme.Sizes
import com.aoturbo.app.ui.theme.Space

@Immutable
class SettingsActions(
    val onBack: () -> Unit = {},
    val onMode: (CompileMode) -> Unit = {},
    val onAddOnParts: (Boolean) -> Unit = {},
    val onShield: (Boolean) -> Unit = {},
    val onTheme: (ThemeChoice) -> Unit = {},
    val onDisconnect: () -> Unit = {},
    val onOneTapSwitch: () -> Unit = {},
    val onDeveloperOptions: () -> Unit = {},
    val onPrivacy: () -> Unit = {},
    val onActivityLog: () -> Unit = {}
)

@Composable
fun SettingsScreen(
    settings: AppSettings,
    isConnected: Boolean,
    protectedCount: Int,
    batteryTempC: Float,
    versionName: String,
    actions: SettingsActions,
    modifier: Modifier = Modifier
) {
    Page(stringResource(R.string.settings_title), actions.onBack, modifier) {
        SectionTitle(stringResource(R.string.settings_optimization), Modifier.padding(top = 0.dp))
        RowGroup(
            Modifier.selectableGroup(),
            {
                ChoiceRow(
                    stringResource(R.string.settings_full),
                    stringResource(R.string.settings_full_body),
                    selected = settings.compileMode == CompileMode.SPEED,
                    onSelect = { actions.onMode(CompileMode.SPEED) }
                )
            },
            {
                ChoiceRow(
                    stringResource(R.string.settings_partial),
                    stringResource(R.string.settings_partial_body),
                    selected = settings.compileMode == CompileMode.SPEED_PROFILE,
                    onSelect = { actions.onMode(CompileMode.SPEED_PROFILE) }
                )
            }
        )
        RowGroup(
            Modifier.padding(top = Space.sm),
            {
                SwitchRow(
                    stringResource(R.string.settings_parts),
                    stringResource(R.string.settings_parts_body),
                    settings.includeSecondaryDex,
                    actions.onAddOnParts
                )
            },
            {
                val body = if (protectedCount > 0) {
                    pluralStringResource(R.plurals.settings_shield_found, protectedCount, protectedCount)
                } else {
                    stringResource(R.string.settings_shield_body)
                }
                SwitchRow(stringResource(R.string.settings_shield), body, settings.protectSensitiveApps, actions.onShield)
            },
            {
                FactRow(
                    R.drawable.ic_temperature,
                    stringResource(R.string.settings_heat),
                    stringResource(
                        R.string.settings_heat_body,
                        ThermalSnapshot.DEFAULT_PAUSE_TEMP_C.toInt(),
                        temperature(batteryTempC)
                    )
                )
            }
        )

        SectionTitle(stringResource(R.string.settings_connection))
        RowGroup(
            Modifier,
            if (!isConnected) null else ({
                LinkRow(
                    R.drawable.ic_power,
                    stringResource(R.string.action_disconnect),
                    stringResource(R.string.settings_disconnect_body),
                    actions.onDisconnect
                )
            }),
            {
                LinkRow(
                    R.drawable.ic_add,
                    stringResource(R.string.settings_tile),
                    stringResource(R.string.settings_tile_body),
                    actions.onOneTapSwitch
                )
            },
            {
                LinkRow(
                    R.drawable.ic_wireless_debugging,
                    stringResource(R.string.settings_developer),
                    stringResource(R.string.settings_developer_body),
                    actions.onDeveloperOptions,
                    end = R.drawable.ic_open_outside
                )
            }
        )

        SectionTitle(stringResource(R.string.settings_theme))
        ThemePicker(settings.theme, actions.onTheme)

        SectionTitle(stringResource(R.string.settings_about))
        RowGroup(
            Modifier,
            {
                LinkRow(
                    R.drawable.ic_lock,
                    stringResource(R.string.privacy_title),
                    stringResource(R.string.settings_privacy_body),
                    actions.onPrivacy
                )
            },
            {
                LinkRow(
                    R.drawable.ic_note,
                    stringResource(R.string.log_title),
                    stringResource(R.string.settings_log_body),
                    actions.onActivityLog
                )
            },
            {
                FactRow(
                    R.drawable.ic_developer,
                    stringResource(R.string.settings_version),
                    stringResource(R.string.settings_version_body, versionName)
                )
            }
        )
    }
}

@Composable
private fun ThemePicker(selected: ThemeChoice, onSelect: (ThemeChoice) -> Unit) {
    val options = listOf(
        ThemeChoice.SAME_AS_PHONE to R.string.theme_phone,
        ThemeChoice.LIGHT to R.string.theme_light,
        ThemeChoice.DARK to R.string.theme_dark
    )
    val group = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(28.dp))
        .background(AOTurboTheme.colors.card)
        .padding(Space.xxs)
        .selectableGroup()
    if (AOTurboTheme.window.hasLargeText) {
        Column(group, verticalArrangement = Arrangement.spacedBy(Space.xxs)) {
            options.forEach { (choice, name) -> ThemeOption(name, choice == selected, Modifier.fillMaxWidth()) { onSelect(choice) } }
        }
    } else {
        Row(group, horizontalArrangement = Arrangement.spacedBy(Space.xxs)) {
            options.forEach { (choice, name) -> ThemeOption(name, choice == selected, Modifier.weight(1f)) { onSelect(choice) } }
        }
    }
}

@Composable
private fun ThemeOption(name: Int, isSelected: Boolean, modifier: Modifier, onSelect: () -> Unit) {
    val colors = AOTurboTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(Shapes.pill)
            .background(if (isSelected) colors.brand else Color.Transparent)
            .selectable(isSelected, role = Role.RadioButton, onClick = onSelect)
            .heightIn(min = Sizes.touch)
            .padding(horizontal = Space.xs, vertical = 6.dp)
    ) {
        Text(
            stringResource(name),
            style = AOTurboTheme.type.label,
            color = if (isSelected) colors.onBrand else colors.ink,
            textAlign = TextAlign.Center
        )
    }
}
