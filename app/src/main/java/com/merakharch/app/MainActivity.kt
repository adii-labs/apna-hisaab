package com.merakharch.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.merakharch.app.data.ThemeMode
import com.merakharch.app.ui.LanguageSelectionScreen
import com.merakharch.app.ui.LockScreen
import com.merakharch.app.ui.MainApp
import com.merakharch.app.ui.theme.MeraKharchTheme
import com.merakharch.app.util.LocalStrings
import com.merakharch.app.util.stringsFor
import com.merakharch.app.viewmodel.MainViewModel

class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val vm: MainViewModel = viewModel()
            val settingsOrNull by vm.settings.collectAsStateWithLifecycle()

            // Wait for DataStore to emit real settings before deciding Lock or Language screen
            if (settingsOrNull == null) {
                MeraKharchTheme(themeMode = ThemeMode.SYSTEM) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    )
                }
                return@setContent
            }

            val settings = settingsOrNull!!
            var unlockedThisSession by rememberSaveable { mutableStateOf(false) }

            val shouldShowLock = settings.appLockEnabled &&
                settings.appPasscode.length >= 4 &&
                !unlockedThisSession

            MeraKharchTheme(themeMode = settings.themeMode) {
                CompositionLocalProvider(LocalStrings provides stringsFor(settings.appLang)) {
                    when {
                        !settings.languageSelected -> {
                            LanguageSelectionScreen(
                                initialLang = settings.appLang,
                                onContinue = { chosenLang -> vm.setLanguage(chosenLang) }
                            )
                        }
                        shouldShowLock -> {
                            LockScreen(
                                expectedPin = settings.appPasscode,
                                biometricEnabled = settings.biometricEnabled,
                                onUnlocked = { unlockedThisSession = true }
                            )
                        }
                        else -> {
                            MainApp(
                                viewModel = vm,
                                settings = settings,
                                onRequestLockNow = { unlockedThisSession = false }
                            )
                        }
                    }
                }
            }
        }
    }
}
