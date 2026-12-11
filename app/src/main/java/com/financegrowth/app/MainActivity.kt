package com.financegrowth.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.financegrowth.app.data.ThemeMode
import com.financegrowth.app.ui.LanguageSelectionScreen
import com.financegrowth.app.ui.LockScreen
import com.financegrowth.app.ui.MainApp
import com.financegrowth.app.ui.theme.BrandBlue
import com.financegrowth.app.ui.theme.FinanceGrowthTheme
import com.financegrowth.app.util.LocalStrings
import com.financegrowth.app.util.stringsFor
import com.financegrowth.app.viewmodel.MainViewModel

class MainActivity : FragmentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settingsOrNull by viewModel.settings.collectAsState()
            var unlockedThisSession by rememberSaveable { mutableStateOf(false) }

            // Auto-lock when app goes to background (ignores screen rotation)
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner, settingsOrNull?.appLockEnabled) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_STOP && !isChangingConfigurations) {
                        if (settingsOrNull?.appLockEnabled == true && settingsOrNull?.appPasscode?.isNotBlank() == true) {
                            unlockedThisSession = false
                        }
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            val activeTheme = settingsOrNull?.themeMode ?: ThemeMode.SYSTEM

            FinanceGrowthTheme(themeMode = activeTheme) {
                val settings = settingsOrNull
                if (settings == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = BrandBlue)
                    }
                } else {
                    CompositionLocalProvider(LocalStrings provides stringsFor(settings.appLang)) {
                        val isLocked = settings.appLockEnabled &&
                            settings.appPasscode.isNotBlank() &&
                            !unlockedThisSession

                        when {
                            !settings.languageSelected -> {
                                LanguageSelectionScreen(
                                    initialLang = settings.appLang,
                                    onContinue = { lang -> viewModel.setLanguage(lang) }
                                )
                            }
                            isLocked -> {
                                LockScreen(
                                    expectedPin = settings.appPasscode,
                                    biometricEnabled = settings.biometricEnabled,
                                    onUnlocked = { unlockedThisSession = true }
                                )
                            }
                            else -> {
                                MainApp(
                                    viewModel = viewModel,
                                    settings = settings,
                                    onLockNow = { unlockedThisSession = false }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
