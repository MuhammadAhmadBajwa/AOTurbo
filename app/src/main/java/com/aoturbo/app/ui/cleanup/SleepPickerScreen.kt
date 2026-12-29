package com.aoturbo.app.ui.cleanup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.aoturbo.app.R
import com.aoturbo.app.domain.model.AppDexInfo
import com.aoturbo.app.domain.model.StandbyBucket
import com.aoturbo.app.ui.components.AppButton
import com.aoturbo.app.ui.components.AppIcon
import com.aoturbo.app.ui.components.BottomActionBar
import com.aoturbo.app.ui.components.LazyPage
import com.aoturbo.app.ui.components.LeadText
import com.aoturbo.app.ui.components.LineIcon
import com.aoturbo.app.ui.theme.AOTurboTheme
import com.aoturbo.app.ui.theme.Shapes
import com.aoturbo.app.ui.theme.Sizes
import com.aoturbo.app.ui.theme.Space

/** The person ticks the apps themselves. Nothing is ticked beforehand, because sleep can delay messages. */
@Composable
fun SleepPickerScreen(
    apps: List<AppDexInfo>,
    onBack: () -> Unit,
    onSleep: (List<AppDexInfo>) -> Unit,
    modifier: Modifier = Modifier
) {
    var picked by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val chosen = apps.filter { it.packageName in picked }

    LazyPage(
        title = stringResource(R.string.sleep_title),
        onBack = onBack,
        modifier = modifier,
        bottomBar = {
            BottomActionBar {
                AppButton(
                    if (chosen.isEmpty()) stringResource(R.string.sleep_pick_one)
                    else pluralStringResource(R.plurals.sleep_action, chosen.size, chosen.size),
                    { onSleep(chosen) },
                    Modifier.fillMaxWidth(),
                    icon = R.drawable.ic_sleep,
                    enabled = chosen.isNotEmpty()
                )
            }
        }
    ) {
        item { LeadText(stringResource(R.string.sleep_lead), Modifier.padding(horizontal = Space.xs).padding(bottom = Space.sm)) }
        itemsIndexed(apps, key = { _, app -> app.packageName }) { index, app ->
            SleepRow(
                app = app,
                isPicked = app.packageName in picked,
                onPick = { isPicked -> picked = if (isPicked) picked + app.packageName else picked - app.packageName },
                modifier = Modifier
                    .padding(bottom = 3.dp)
                    .clip(Shapes.listRow(index, apps.size))
            )
        }
        item { LeadText(stringResource(R.string.sleep_not_listed), Modifier.padding(horizontal = Space.xs, vertical = Space.md)) }
    }
}

@Composable
private fun SleepRow(app: AppDexInfo, isPicked: Boolean, onPick: (Boolean) -> Unit, modifier: Modifier) {
    val colors = AOTurboTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .background(colors.card)
            .toggleable(isPicked, role = Role.Checkbox, onValueChange = onPick)
            .heightIn(min = Sizes.row)
            .padding(horizontal = 14.dp, vertical = Space.xs)
    ) {
        AppIcon(app.packageName, app.appName)
        Column(Modifier.weight(1f)) {
            Text(app.appName, style = AOTurboTheme.type.rowTitle, color = colors.ink)
            Text(
                stringResource(if (app.standbyBucket == StandbyBucket.ACTIVE) R.string.sleep_recent else R.string.sleep_sometimes),
                style = AOTurboTheme.type.small,
                color = colors.inkSoft
            )
        }
        TickBox(isPicked)
    }
}

@Composable
private fun TickBox(isTicked: Boolean) {
    val colors = AOTurboTheme.colors
    val shape = RoundedCornerShape(9.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(28.dp)
            .clip(shape)
            .then(if (isTicked) Modifier.background(colors.brand) else Modifier.border(2.dp, colors.control, shape))
    ) {
        if (isTicked) LineIcon(R.drawable.ic_check, tint = colors.onBrand, size = 20.dp)
    }
}
