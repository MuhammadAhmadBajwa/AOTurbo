package com.aoturbo.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.aoturbo.app.ui.theme.AOTurboTheme
import com.aoturbo.app.ui.theme.Shapes

/** One thing to do, with a hint for people who get stuck there. */
data class StepText(val text: String, val hint: String? = null)

/** What to do, in order. Two or three lines that each start with a verb. */
@Composable
fun NumberedSteps(steps: List<StepText>, modifier: Modifier = Modifier) {
    val colors = AOTurboTheme.colors
    val type = AOTurboTheme.type
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        steps.forEachIndexed { index, step ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.semantics(mergeDescendants = true) { }
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(28.dp).clip(Shapes.pill).background(colors.tint)
                ) {
                    Text((index + 1).toString(), style = type.label, color = colors.onTint)
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
                    modifier = Modifier.weight(1f).heightIn(min = 28.dp).padding(top = 2.dp)
                ) {
                    Text(step.text, style = type.bodyStrong, color = colors.ink)
                    if (step.hint != null) Text(step.hint, style = type.small, color = colors.inkSoft)
                }
            }
        }
    }
}
