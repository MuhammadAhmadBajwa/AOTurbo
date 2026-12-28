package com.aoturbo.app.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.aoturbo.app.R
import com.aoturbo.app.domain.setup.PhoneMaker
import com.aoturbo.app.ui.components.AppButton
import com.aoturbo.app.ui.components.AppSheet
import com.aoturbo.app.ui.components.ButtonKind
import com.aoturbo.app.ui.components.ChoiceRow
import com.aoturbo.app.ui.components.LeadText
import com.aoturbo.app.ui.components.LinkRow
import com.aoturbo.app.ui.components.RowGroup
import com.aoturbo.app.ui.components.SheetHeader
import com.aoturbo.app.ui.setup.label
import com.aoturbo.app.ui.setup.phoneGuide
import com.aoturbo.app.ui.theme.Space

/** Says why it is safer to turn Wireless debugging off, and leads to the switch. */
@Composable
fun DisconnectSheet(onDismiss: () -> Unit, onDisconnect: () -> Unit, onOneTapSwitch: () -> Unit) = AppSheet(onDismiss) {
    SheetHeader(stringResource(R.string.disconnect_title), onDismiss)
    LeadText(stringResource(R.string.disconnect_body), Modifier.padding(top = Space.xs, bottom = Space.md))
    AppButton(
        stringResource(R.string.action_open_developer_options),
        onDisconnect,
        Modifier.fillMaxWidth(),
        icon = R.drawable.ic_open_outside
    )
    RowGroup(Modifier.padding(top = Space.sm), {
        LinkRow(
            R.drawable.ic_add,
            stringResource(R.string.disconnect_often),
            stringResource(R.string.disconnect_often_body),
            onOneTapSwitch
        )
    })
    AppButton(stringResource(R.string.action_stay_connected), onDismiss, Modifier.fillMaxWidth(), ButtonKind.TEXT)
}

/** Asked before the protection of banking and security apps goes off. Keeping it is the main button. */
@Composable
fun ShieldSheet(onDismiss: () -> Unit, onTurnOff: () -> Unit) = AppSheet(onDismiss) {
    SheetHeader(stringResource(R.string.shield_title), onDismiss)
    LeadText(stringResource(R.string.shield_body), Modifier.padding(top = Space.xs, bottom = Space.md))
    AppButton(stringResource(R.string.shield_keep), onDismiss, Modifier.fillMaxWidth(), icon = R.drawable.ic_shield)
    AppButton(stringResource(R.string.shield_off), onTurnOff, Modifier.fillMaxWidth(), ButtonKind.TEXT)
}

@Composable
fun TroubleSheet(
    maker: PhoneMaker,
    onDismiss: () -> Unit,
    onLookAgain: () -> Unit,
    onTypePort: () -> Unit,
    onPairAgain: () -> Unit,
    onFindDeveloperOptions: () -> Unit
) = AppSheet(onDismiss) {
    SheetHeader(stringResource(R.string.action_having_trouble), onDismiss)
    RowGroup(
        Modifier.padding(top = Space.sm),
        {
            LinkRow(
                R.drawable.ic_refresh,
                stringResource(R.string.trouble_retry_title),
                stringResource(R.string.trouble_retry_body),
                onLookAgain
            )
        },
        {
            LinkRow(
                R.drawable.ic_note,
                stringResource(R.string.trouble_port_title),
                stringResource(R.string.trouble_port_body),
                onTypePort
            )
        },
        {
            LinkRow(
                R.drawable.ic_phone,
                stringResource(R.string.trouble_pair_title),
                stringResource(R.string.trouble_pair_body),
                onPairAgain
            )
        },
        {
            LinkRow(
                R.drawable.ic_info,
                stringResource(R.string.trouble_where_title),
                stringResource(R.string.trouble_where_body, stringResource(maker.label)),
                onFindDeveloperOptions
            )
        }
    )
}

@Composable
fun PhoneMakerSheet(selected: PhoneMaker, onDismiss: () -> Unit, onSelect: (PhoneMaker) -> Unit) = AppSheet(onDismiss) {
    SheetHeader(stringResource(R.string.maker_sheet_title), onDismiss)
    RowGroup(
        Modifier.padding(top = Space.sm).selectableGroup(),
        *PhoneMaker.entries.map<PhoneMaker, @Composable () -> Unit> { maker ->
            {
                ChoiceRow(
                    stringResource(maker.label),
                    phoneGuide(maker).wholePath,
                    selected = maker == selected,
                    onSelect = { onSelect(maker) }
                )
            }
        }.toTypedArray()
    )
}

/** Some makers allow changes to other apps only with one more switch. This names it. */
@Composable
fun RefusedSheet(maker: PhoneMaker, onDismiss: () -> Unit, onOpenDeveloperOptions: () -> Unit) = AppSheet(onDismiss) {
    val name = stringResource(maker.label)
    SheetHeader(stringResource(R.string.refused_title), onDismiss)
    LeadText(
        when (maker) {
            PhoneMaker.XIAOMI -> stringResource(R.string.refused_body_xiaomi, name)
            PhoneMaker.OPPO -> stringResource(R.string.refused_body_oppo, name)
            else -> stringResource(R.string.refused_body)
        },
        Modifier.padding(top = Space.xs, bottom = Space.md)
    )
    AppButton(
        stringResource(R.string.action_open_developer_options),
        onOpenDeveloperOptions,
        Modifier.fillMaxWidth(),
        icon = R.drawable.ic_open_outside
    )
}
