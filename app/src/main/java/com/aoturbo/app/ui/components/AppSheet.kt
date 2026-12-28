package com.aoturbo.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.aoturbo.app.R
import com.aoturbo.app.ui.theme.AOTurboTheme
import com.aoturbo.app.ui.theme.Shapes
import com.aoturbo.app.ui.theme.Space

/**
 * Something that belongs to the screen below it: one app, one question, one short choice.
 * It closes with Back, a tap outside, a pull down, and the button at the top.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val colors = AOTurboTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.ground,
        contentColor = colors.ink,
        scrimColor = colors.scrim,
        shape = Shapes.sheet,
        sheetMaxWidth = 560.dp,
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = Space.xxs)
                    .size(width = 36.dp, height = 5.dp)
                    .clip(Shapes.pill)
                    .background(colors.line)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.lg)
                .padding(top = Space.xs, bottom = Space.lg)
                .navigationBarsPadding(),
            content = content
        )
    }
}

@Composable
fun SheetHeader(title: String, onClose: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            title,
            style = AOTurboTheme.type.pageTitle,
            color = AOTurboTheme.colors.ink,
            modifier = Modifier.weight(1f).semantics { heading() }
        )
        IconAction(R.drawable.ic_close, stringResource(R.string.action_close), onClose)
    }
}

/** The one paragraph under the title of a sheet or a page. */
@Composable
fun LeadText(text: String, modifier: Modifier = Modifier) {
    Text(text, style = AOTurboTheme.type.body, color = AOTurboTheme.colors.inkSoft, modifier = modifier)
}
