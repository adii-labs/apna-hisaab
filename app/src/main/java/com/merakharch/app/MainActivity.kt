package com.merakharch.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.merakharch.app.ui.LockScreen
import com.merakharch.app.ui.MainApp
import com.merakharch.app.ui.theme.MeraKharchTheme
import com.merakharch.app.viewmodel.MainViewModel

class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val vm: MainViewModel = viewModel()
            val settings by vm.settings.collectAsStateWithLifecycle()

            var unlockedThisSession by rememberSaveable { mutableStateOf(false) }

            // If user turns off App Lock in Settings, keep unlocked
            LaunchedEffect(settings.appLockEnabled) {
                if (!settings.appLockEnabled) {
                    unlockedThisSession = true
                }
            }

            val shouldShowLock = settings.appLockEnabled &&
                settings.appPin.length == 4 &&
                !unlockedThisSession

            MeraKharchTheme(themeMode = settings.themeMode) {
                if (shouldShowLock) {
                    LockScreen(
                        expectedPin = settings.appPin,
                        biometricEnabled = settings.biometricEnabled,
                        onUnlocked = { unlockedThisSession = true }
                    )
                } else {
                    MainApp(
                        viewModel = vm,
                        onRequestLockNow = { unlockedThisSession = false }
                    )
                }
            }
        }
    }
}
