package com.aoturbo.app.data.service

import android.content.Context
import com.aoturbo.app.R
import com.aoturbo.app.domain.setup.GuideGoal
import com.aoturbo.app.domain.setup.PhoneMaker

/** Title and one line for the notification that lies on top of Android's settings. */
internal data class GuideText(val title: String, val body: String)

internal object SetupGuideTexts {

    fun of(context: Context, guide: SetupGuide): GuideText {
        val (title, body) = if (guide.isReached) reached(guide.goal) else return waiting(context, guide)
        return GuideText(context.getString(title), context.getString(body))
    }

    private fun waiting(context: Context, guide: SetupGuide): GuideText = when (guide.goal) {
        GuideGoal.SHOW_DEVELOPER_OPTIONS -> tapSevenTimes(context, guide.maker)
        GuideGoal.TURN_ON_WIRELESS_DEBUGGING -> GuideText(
            context.getString(R.string.note_wireless_title),
            context.getString(R.string.note_wireless_body)
        )
        GuideGoal.PAIR -> GuideText(
            context.getString(R.string.note_pair_waiting_title),
            context.getString(R.string.note_pair_waiting_body)
        )
        GuideGoal.TURN_ON_AGAIN -> GuideText(
            context.getString(R.string.note_again_title),
            context.getString(R.string.note_again_body)
        )
        GuideGoal.TURN_OFF -> GuideText(
            context.getString(R.string.note_off_title),
            context.getString(R.string.note_off_body)
        )
    }

    private fun tapSevenTimes(context: Context, maker: PhoneMaker): GuideText {
        val path = context.resources.getStringArray(maker.pathToBuildNumber)
        val line = path.last()
        // The first entry is the page that AOTurbo opens. A page in between has to be opened by hand.
        val pageBefore = path.drop(1).dropLast(1).firstOrNull()
        return GuideText(
            title = context.getString(R.string.note_build_title, line),
            body = if (pageBefore != null) {
                context.getString(R.string.note_build_body_inside, pageBefore)
            } else {
                context.getString(R.string.note_build_body)
            }
        )
    }

    private fun reached(goal: GuideGoal): Pair<Int, Int> = when (goal) {
        GuideGoal.SHOW_DEVELOPER_OPTIONS -> R.string.note_step1_done_title to R.string.note_step1_done_body
        GuideGoal.TURN_ON_WIRELESS_DEBUGGING -> R.string.note_step2_done_title to R.string.note_step2_done_body
        GuideGoal.PAIR -> R.string.note_paired_title to R.string.note_paired_body
        GuideGoal.TURN_ON_AGAIN -> R.string.note_again_done_title to R.string.note_back_body
        GuideGoal.TURN_OFF -> R.string.note_off_done_title to R.string.note_back_body
    }
}

/** The menu names from the page that AOTurbo opens to the line to tap. */
val PhoneMaker.pathToBuildNumber: Int
    get() = when (this) {
        PhoneMaker.SAMSUNG -> R.array.path_samsung
        PhoneMaker.XIAOMI -> R.array.path_xiaomi
        PhoneMaker.OPPO -> R.array.path_oppo
        PhoneMaker.VIVO -> R.array.path_vivo
        PhoneMaker.TRANSSION -> R.array.path_transsion
        PhoneMaker.PIXEL -> R.array.path_pixel
        PhoneMaker.OTHER -> R.array.path_other
    }
