package com.aoturbo.app.ui.setup

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.aoturbo.app.R
import com.aoturbo.app.data.service.pathToBuildNumber
import com.aoturbo.app.domain.setup.PhoneMaker
import com.aoturbo.app.ui.components.StepText

/** The way to the build number on one maker's phones, in the words of that maker's own settings. */
class PhoneGuide(private val path: List<String>, private val hint: String?) {
    /** The page that AOTurbo opens. */
    val firstPage: String get() = path.first()

    /** A page in between, which has to be opened by hand. Not every maker has one. */
    val pageBefore: String? get() = path.drop(1).dropLast(1).firstOrNull()

    /** The line that has to be tapped 7 times. */
    val line: String get() = path.last()

    val wholePath: String get() = path.joinToString(", ")

    @Composable
    @ReadOnlyComposable
    fun steps(): List<StepText> {
        val before = pageBefore
        return listOf(
            if (before != null) StepText(stringResource(R.string.step1_tap_page, before))
            else StepText(stringResource(R.string.step1_find_line, line), hint),
            StepText(
                if (before != null) stringResource(R.string.step1_tap_line_7, line)
                else stringResource(R.string.step1_tap_7)
            ),
            StepText(stringResource(R.string.step1_pin))
        )
    }
}

@Composable
@ReadOnlyComposable
fun phoneGuide(maker: PhoneMaker): PhoneGuide = PhoneGuide(
    path = stringArrayResource(maker.pathToBuildNumber).toList(),
    hint = maker.hint?.let { stringResource(it) }
)

@get:StringRes
val PhoneMaker.label: Int
    get() = when (this) {
        PhoneMaker.SAMSUNG -> R.string.maker_samsung
        PhoneMaker.XIAOMI -> R.string.maker_xiaomi
        PhoneMaker.OPPO -> R.string.maker_oppo
        PhoneMaker.VIVO -> R.string.maker_vivo
        PhoneMaker.TRANSSION -> R.string.maker_transsion
        PhoneMaker.PIXEL -> R.string.maker_pixel
        PhoneMaker.OTHER -> R.string.maker_other
    }

private val PhoneMaker.hint: Int?
    get() = when (this) {
        PhoneMaker.XIAOMI -> R.string.hint_line_xiaomi
        PhoneMaker.VIVO -> R.string.hint_line_vivo
        PhoneMaker.TRANSSION -> R.string.hint_line_transsion
        PhoneMaker.PIXEL -> R.string.hint_line_pixel
        PhoneMaker.OTHER -> R.string.hint_line_other
        PhoneMaker.SAMSUNG, PhoneMaker.OPPO -> null
    }
