package com.aoturbo.app.ui.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.aoturbo.app.R
import com.aoturbo.app.ui.components.Notice
import com.aoturbo.app.ui.theme.AOTurboTheme
import com.aoturbo.app.ui.theme.Shapes
import com.aoturbo.app.ui.theme.Space

/*
 * What is typed here is only remembered, never saved. It is gone when the page closes, and the window is
 * kept out of screenshots and recordings as long as AOTurbo is not connected (see MainActivity).
 */

@Composable
internal fun PairInAppPage(state: SetupUiState, actions: SetupActions, modifier: Modifier) {
    var code by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("") }
    val submit = {
        actions.onPairInApp(code, port)
        // Kept only when it has to be corrected. A code works once.
        if (PairingInput.problemIn(code, port) == null) code = ""
    }
    SetupPage(
        title = stringResource(if (state.areNotificationsOn) R.string.hand_title else R.string.hand_title_no_notes),
        body = stringResource(R.string.hand_body),
        modifier = modifier,
        onBack = actions.onBack,
        step = 3,
        news = state.news,
        picture = { CodePicture(showsPort = true) },
        content = {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm), modifier = Modifier.padding(top = Space.md)) {
                DigitField(
                    label = stringResource(R.string.hand_code),
                    hint = stringResource(R.string.hand_code_hint),
                    value = code,
                    onValue = { code = it },
                    maxLength = PairingInput.CODE_LENGTH,
                    hasProblem = state.problem == PairingInput.Problem.CODE,
                    modifier = Modifier.weight(1f)
                )
                DigitField(
                    label = stringResource(R.string.hand_port),
                    hint = stringResource(R.string.hand_port_hint),
                    value = port,
                    onValue = { port = it },
                    maxLength = PairingInput.PORT_LENGTH,
                    hasProblem = state.problem == PairingInput.Problem.PORT,
                    modifier = Modifier.weight(1f),
                    onDone = submit
                )
            }
            ProblemLine(state.problem)
        },
        actions = {
            ActionButton(R.string.hand_pair, submit, isBusy = state.isBusy)
            if (!state.areNotificationsOn) {
                TextButton(R.string.hand_notes_on, actions.onTurnOnNotifications, R.drawable.ic_bell)
            }
        }
    )
}

@Composable
internal fun PortPage(state: SetupUiState, actions: SetupActions, modifier: Modifier) {
    var port by remember { mutableStateOf("") }
    val submit = { actions.onConnectByPort(port) }
    SetupPage(
        title = stringResource(R.string.notfound_title),
        body = stringResource(R.string.notfound_body),
        modifier = modifier,
        onBack = actions.onBack,
        picture = { PortPicture() },
        content = {
            DigitField(
                label = stringResource(R.string.hand_port),
                hint = stringResource(R.string.hand_port_hint),
                value = port,
                onValue = { port = it },
                maxLength = PairingInput.PORT_LENGTH,
                hasProblem = state.problem != null,
                modifier = Modifier.fillMaxWidth().padding(top = Space.md),
                onDone = submit
            )
            ProblemLine(state.problem)
        },
        actions = {
            ActionButton(R.string.action_connect, submit, isBusy = state.isBusy)
            TextButton(R.string.notfound_again, actions.onConnect, R.drawable.ic_refresh)
        }
    )
}

@Composable
private fun ProblemLine(problem: PairingInput.Problem?) {
    val text = when (problem) {
        PairingInput.Problem.CODE -> R.string.hand_code_wrong
        PairingInput.Problem.PORT -> R.string.hand_port_wrong
        null -> return
    }
    Notice(stringResource(text), Modifier.padding(top = Space.sm), isProblem = true)
}

@Composable
private fun DigitField(
    label: String,
    hint: String,
    value: String,
    onValue: (String) -> Unit,
    maxLength: Int,
    hasProblem: Boolean,
    modifier: Modifier = Modifier,
    onDone: (() -> Unit)? = null
) {
    val colors = AOTurboTheme.colors
    val type = AOTurboTheme.type
    val interaction = remember { MutableInteractionSource() }
    val isFocused by interaction.collectIsFocusedAsState()
    // Digits read from left to right in every language, also in Urdu and Arabic.
    val style = type.heading.copy(color = colors.ink, textDirection = TextDirection.Ltr)
    val edge = when {
        hasProblem -> colors.heat
        isFocused -> colors.actionEdge
        else -> colors.control
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = type.label, color = colors.ink)
        BasicTextField(
            value = value,
            onValueChange = { typed -> onValue(typed.filter { it in '0'..'9' }.take(maxLength)) },
            singleLine = true,
            textStyle = style,
            cursorBrush = SolidColor(colors.brand),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.NumberPassword,
                imeAction = if (onDone != null) ImeAction.Done else ImeAction.Next
            ),
            keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
            interactionSource = interaction,
            modifier = Modifier.fillMaxWidth().semantics {
                contentDescription = "$label, $hint"
                if (hasProblem) error(hint)
            },
            decorationBox = { field ->
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .clip(Shapes.field)
                        .background(colors.card)
                        .border(if (isFocused || hasProblem) 2.dp else 1.5.dp, edge, Shapes.field)
                        .heightIn(min = 56.dp)
                        .padding(horizontal = Space.md)
                ) {
                    if (value.isEmpty()) Text(hint, style = type.body, color = colors.inkSoft)
                    field()
                }
            }
        )
    }
}
