package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppLang
import com.example.data.AppPreferences
import com.example.data.ThemeMode
import com.example.ui.AmarDokanApp
import com.example.ui.theme.AmarDokanTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val prefs = remember { AppPreferences(applicationContext) }
            val scope = rememberCoroutineScope()
            val lang by prefs.language.collectAsStateWithLifecycle(initialValue = AppLang.BN)
            val themeMode by prefs.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.LIGHT)
            val guideDismissed by prefs.guideDismissed.collectAsStateWithLifecycle(initialValue = false)

            AmarDokanTheme(themeMode = themeMode) {
                AmarDokanApp(
                    lang = lang,
                    themeMode = themeMode,
                    guideDismissed = guideDismissed,
                    onLanguageChange = { next -> scope.launch { prefs.setLanguage(next) } },
                    onThemeChange = { next -> scope.launch { prefs.setThemeMode(next) } },
                    onSetGuideDismissed = { dismissed -> scope.launch { prefs.setGuideDismissed(dismissed) } },
                )
            }
        }
    }
}
