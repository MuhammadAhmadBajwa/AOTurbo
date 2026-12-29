package com.aoturbo.app.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics

/** Screen readers say this text again when it changes, without interrupting the person. */
fun Modifier.announceChanges(): Modifier = semantics { liveRegion = LiveRegionMode.Polite }

/** A picture that only repeats what the words beside it say. Screen readers skip it. */
fun Modifier.decorative(): Modifier = clearAndSetSemantics { }
