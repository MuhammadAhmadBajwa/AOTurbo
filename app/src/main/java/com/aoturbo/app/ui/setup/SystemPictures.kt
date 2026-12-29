package com.aoturbo.app.ui.setup

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoturbo.app.R
import com.aoturbo.app.ui.components.LineIcon
import com.aoturbo.app.ui.components.decorative
import com.aoturbo.app.ui.theme.AOTurboTheme
import com.aoturbo.app.ui.theme.LocalMotionEnabled
import com.aoturbo.app.ui.theme.Shapes
import com.aoturbo.app.ui.theme.Space
import com.aoturbo.app.ui.theme.SystemPictureColors
import kotlinx.coroutines.delay

/**
 * Small pictures of what Android will show, with the thing to press in an orange frame. They use the
 * phone's own font and plain colors, so that nobody takes them for a part of AOTurbo. The steps below
 * say the same in words, so screen readers skip them. The numbers are made up.
 */
@Composable
private fun PictureCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .shadow(10.dp, Shapes.count, clip = false)
            .clip(Shapes.count)
            .background(pictureColors.paper)
            .padding(6.dp)
            .decorative(),
        content = content
    )
}

private val pictureColors: SystemPictureColors
    @Composable get() = AOTurboTheme.systemPicture

private val rowShape = RoundedCornerShape(14.dp)

@Composable
private fun PictureRow(
    title: String,
    body: String? = null,
    isMarked: Boolean = false,
    end: @Composable () -> Unit = {}
) {
    val frame = if (isMarked) Modifier.border(3.dp, AOTurboTheme.colors.action, rowShape) else Modifier
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
        modifier = Modifier
            .fillMaxWidth()
            .then(frame)
            .heightIn(min = 56.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Column(Modifier.weight(1f)) {
            SystemText(title, isStrong = true)
            if (body != null) SystemText(body, isSmall = true)
        }
        end()
    }
}

@Composable
private fun SystemText(text: String, modifier: Modifier = Modifier, isStrong: Boolean = false, isSmall: Boolean = false) {
    val type = AOTurboTheme.type
    val style = if (isSmall) type.small else type.body
    Text(
        text,
        style = style.copy(fontFamily = FontFamily.Default, fontWeight = if (isStrong) FontWeight.Medium else FontWeight.Normal),
        color = if (isSmall) pictureColors.inkSoft else pictureColors.ink,
        modifier = modifier
    )
}

/** Android's switch. With [showsHow] it goes on by itself after a moment, to show what to do. */
@Composable
private fun SystemSwitch(isOn: Boolean, showsHow: Boolean = false) {
    var isOnNow by remember { mutableStateOf(isOn && !showsHow) }
    val isMoving = LocalMotionEnabled.current
    LaunchedEffect(isOn, showsHow, isMoving) {
        if (showsHow && isMoving) {
            while (true) {
                isOnNow = false
                delay(1_100)
                isOnNow = true
                delay(2_600)
            }
        } else {
            isOnNow = isOn
        }
    }
    val colors = pictureColors
    val track by animateColorAsState(if (isOnNow) colors.switchOn else colors.switchOff, label = "track")
    val place by animateFloatAsState(if (isOnNow) 1f else 0f, label = "thumb")
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier.size(width = 46.dp, height = 28.dp).clip(Shapes.pill).background(track)
    ) {
        Box(
            Modifier
                .offset(x = 4.dp + 18.dp * place)
                .size(20.dp)
                .clip(Shapes.pill)
                .background(Color.White)
        )
    }
}

/** Step 1: the line to tap, and the page that holds it. */
@Composable
fun BuildNumberPicture(guide: PhoneGuide, modifier: Modifier = Modifier, isCompact: Boolean = false) {
    val colors = AOTurboTheme.colors
    val before = guide.pageBefore
    PictureCard(modifier) {
        if (!isCompact) {
            PictureRow(before ?: stringResource(R.string.os_android_version)) {
                if (before != null) LineIcon(R.drawable.ic_next, tint = pictureColors.inkSoft)
            }
        }
        PictureRow(guide.line, isMarked = true) {
            Text(
                stringResource(R.string.step1_badge),
                style = AOTurboTheme.type.small.copy(fontWeight = FontWeight.SemiBold),
                color = colors.onAction,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.action)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

/** Step 2: the switch goes on. */
@Composable
fun WirelessDebuggingPicture(modifier: Modifier = Modifier, isCompact: Boolean = false) = PictureCard(modifier) {
    if (!isCompact) PictureRow(stringResource(R.string.step2_usb_debugging)) { SystemSwitch(isOn = false) }
    PictureRow(stringResource(R.string.check_wireless), isMarked = true) { SystemSwitch(isOn = true, showsHow = true) }
}

@Composable
fun WifiOffPicture(modifier: Modifier = Modifier) = PictureCard(modifier) {
    PictureRow(stringResource(R.string.check_wifi), stringResource(R.string.switch_off), isMarked = true) {
        SystemSwitch(isOn = false)
    }
}

/** Android's box with the pairing code. */
@Composable
fun CodePicture(modifier: Modifier = Modifier, isOld: Boolean = false, showsPort: Boolean = false) = PictureCard(modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        val caption = when {
            isOld -> R.string.refused_code_picture
            showsPort -> R.string.os_pair_with_device
            else -> R.string.step3_picture_digits
        }
        SystemText(stringResource(caption), isSmall = true)
        Text(
            SAMPLE_CODE,
            style = AOTurboTheme.type.number.copy(
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.5.sp
            ),
            color = if (isOld) pictureColors.inkSoft else pictureColors.ink
        )
        if (showsPort) {
            SystemText(stringResource(R.string.os_address_label), isSmall = true)
            AddressWithPort()
        }
    }
}

/** Where to find the port: the five digits after the colon. */
@Composable
fun PortPicture(modifier: Modifier = Modifier) = PictureCard(modifier) {
    PictureRow(stringResource(R.string.check_wireless), stringResource(R.string.switch_on)) { SystemSwitch(isOn = true) }
    Column(
        Modifier
            .fillMaxWidth()
            .border(3.dp, AOTurboTheme.colors.action, rowShape)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        SystemText(stringResource(R.string.os_address_label), isStrong = true)
        AddressWithPort()
    }
}

@Composable
private fun AddressWithPort() {
    val colors = AOTurboTheme.colors
    Text(
        buildAnnotatedString {
            append("$SAMPLE_ADDRESS:")
            withStyle(SpanStyle(background = colors.action, color = colors.onAction, fontWeight = FontWeight.Medium)) {
                append(SAMPLE_PORT)
            }
        },
        style = AOTurboTheme.type.body.copy(fontFamily = FontFamily.Default),
        color = pictureColors.ink
    )
}

/** AOTurbo's own notification, where the code goes. */
@Composable
fun CodeNotificationPicture(modifier: Modifier = Modifier) = PictureCard(modifier) {
    Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(Space.xxs)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
            Image(painterResource(R.drawable.logo_tile), contentDescription = null, modifier = Modifier.size(20.dp))
            SystemText(stringResource(R.string.app_name), isSmall = true)
        }
        SystemText(stringResource(R.string.note_pair_code_title), isStrong = true)
        Text(
            stringResource(R.string.note_action_enter_code),
            style = AOTurboTheme.type.small.copy(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium),
            color = pictureColors.switchOn
        )
    }
}

// Made up. The address belongs to a range that is reserved for examples (RFC 5737).
private const val SAMPLE_CODE = "482 910"
private const val SAMPLE_ADDRESS = "192.0.2.10"
private const val SAMPLE_PORT = "37123"
