package com.aoturbo.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aoturbo.app.ui.theme.AOTurboTheme
import com.aoturbo.app.ui.theme.Space

private val PAGE_MAX_WIDTH = 640.dp

/** A page that was opened from another screen: back button, title, content that scrolls, main button below. */
@Composable
fun Page(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    headerAction: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    PageFrame(title, onBack, modifier, headerAction, bottomBar) { contentModifier ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = contentModifier.verticalScroll(rememberScrollState())
        ) {
            Column(
                Modifier
                    .widthIn(max = PAGE_MAX_WIDTH)
                    .fillMaxWidth()
                    .padding(horizontal = AOTurboTheme.window.gutter)
                    .padding(top = Space.xxs, bottom = Space.xl),
                content = content
            )
        }
    }
}

/** The same for long lists. */
@Composable
fun LazyPage(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    headerAction: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: LazyListScope.() -> Unit
) {
    PageFrame(title, onBack, modifier, headerAction, bottomBar) { contentModifier ->
        Column(contentModifier, horizontalAlignment = Alignment.CenterHorizontally) {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = AOTurboTheme.window.cardGutter,
                    end = AOTurboTheme.window.cardGutter,
                    top = Space.xxs,
                    bottom = Space.lg
                ),
                verticalArrangement = Arrangement.Top,
                modifier = Modifier.widthIn(max = PAGE_MAX_WIDTH).fillMaxSize(),
                content = content
            )
        }
    }
}

@Composable
private fun PageFrame(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier,
    headerAction: @Composable () -> Unit,
    bottomBar: @Composable () -> Unit,
    content: @Composable (Modifier) -> Unit
) {
    Column(modifier.fillMaxSize().skyBackground().windowInsetsPadding(WindowInsets.safeDrawing)) {
        PageHeader(title, onBack, Modifier.padding(horizontal = Space.xs), headerAction)
        content(Modifier.weight(1f).fillMaxWidth())
        bottomBar()
    }
}
