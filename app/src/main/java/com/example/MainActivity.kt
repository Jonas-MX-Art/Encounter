package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.LocalPrefs
import com.example.core.LocalStrings
import com.example.core.NotificationHelper
import com.example.core.PreferencesStore
import com.example.core.stringsFor
import com.example.ui.PulsoApp
import com.example.ui.theme.PulsoTheme

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.createChannels(this)
        setContent {
            val prefsStore = remember { PreferencesStore(applicationContext) }
            val prefs by prefsStore.prefsFlow.collectAsStateWithLifecycle(initialValue = LocalPrefs())
            CompositionLocalProvider(LocalStrings provides stringsFor(prefs.language)) {
                PulsoTheme(
                    themeMode = prefs.themeMode,
                    useDynamicColor = prefs.useDynamicColor,
                ) {
                    PulsoApp(localPrefs = prefs, prefsStore = prefsStore)
                }
            }
        }
    }
}
