package com.aoturbo.app.ui

import androidx.annotation.StringRes
import com.aoturbo.app.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** One line that shows for a moment, for things that worked and need no answer. */
enum class UiMessage(@StringRes val text: Int) {
    POWER_RESET(R.string.power_reset_done),
    LOG_COPIED(R.string.log_copied)
}

/** Lets any view model say something without knowing which screen is open. */
class UiMessages {
    private val _current = MutableStateFlow<UiMessage?>(null)
    val current: StateFlow<UiMessage?> = _current.asStateFlow()

    private val _isRefusalShown = MutableStateFlow(false)

    /** True while the sheet explains that the phone did not allow a change, and what helps. */
    val isRefusalShown: StateFlow<Boolean> = _isRefusalShown.asStateFlow()

    fun show(message: UiMessage) {
        _current.value = message
    }

    fun dismiss() {
        _current.value = null
    }

    fun showRefusal() {
        _isRefusalShown.value = true
    }

    fun dismissRefusal() {
        _isRefusalShown.value = false
    }
}
