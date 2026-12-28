package com.aoturbo.app.ui

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.aoturbo.app.AOTurboApp
import com.aoturbo.app.core.device.AppLauncher
import com.aoturbo.app.data.connection.ConnectionState
import com.aoturbo.app.di.AppContainer
import com.aoturbo.app.ui.apps.AppPowerViewModel
import com.aoturbo.app.ui.cleanup.CleanUpViewModel
import com.aoturbo.app.ui.setup.SetupViewModel
import com.aoturbo.app.ui.theme.AOTurboTheme
import com.aoturbo.app.ui.theme.isDark
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/** The only screen that other apps can start. It reads nothing from the intent that starts it. */
class MainActivity : ComponentActivity() {
    private val container: AppContainer by lazy { (application as AOTurboApp).container }
    private val mainViewModel: MainViewModel by viewModels { MainViewModel.factory(container) }
    private val setupViewModel: SetupViewModel by viewModels { SetupViewModel.factory(container) }
    private val powerViewModel: AppPowerViewModel by viewModels { AppPowerViewModel.factory(container) }
    private val cleanUpViewModel: CleanUpViewModel by viewModels { CleanUpViewModel.factory(container) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hideFromScreenshotsUntilConnected()
        comeBackWhenAStepIsDone()

        val dependencies = RootDependencies(
            main = mainViewModel,
            setup = setupViewModel,
            power = powerViewModel,
            cleanUp = cleanUpViewModel,
            messages = container.messages,
            phone = ActivityPhoneActions(this)
        )
        setContent {
            val settings by container.preferencesStore.settings.collectAsStateWithLifecycle()
            val isDark = settings.theme.isDark()
            DisposableEffect(isDark) {
                val bars = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { isDark }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
                onDispose { }
            }
            AOTurboTheme(darkTheme = isDark) { AOTurboRoot(dependencies) }
        }
    }

    override fun onResume() {
        super.onResume()
        setupViewModel.onReturned(NotificationManagerCompat.from(this).areNotificationsEnabled())
        mainViewModel.onReturned()
    }

    override fun onPause() {
        setupViewModel.onLeft()
        super.onPause()
    }

    /** Pairing codes and ports can be on screen as long as there is no connection. Set before anything is drawn. */
    private fun hideFromScreenshotsUntilConnected() {
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        container.connection.state
            .onEach { state ->
                if (state == ConnectionState.CONNECTED) {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
            .launchIn(lifecycleScope)
    }

    /**
     * Android's settings were opened on top of this activity, in its own task. So it may bring itself back
     * when the step is done. Where a phone does not allow that, a notification to tap does the same.
     */
    private fun comeBackWhenAStepIsDone() {
        lifecycleScope.launch {
            container.setupGuide.reached.collect { startActivity(AppLauncher.openIntent(this@MainActivity)) }
        }
    }
}
