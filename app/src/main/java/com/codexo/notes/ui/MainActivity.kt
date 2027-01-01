package com.codexo.notes.ui

import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.codexo.notes.data.AppPreferences
import com.codexo.notes.ui.theme.JottyTheme
import com.codexo.notes.ui.theme.backgroundColor
import com.codexo.notes.ui.theme.isDark
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var preferences: AppPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val settings by preferences.settings.collectAsStateWithLifecycle()
            val dark = isDark(settings.theme)
            // The chosen theme can differ from the system's, so the bars and window follow it.
            DisposableEffect(dark) {
                val transparent = Color.Transparent.toArgb()
                val style = SystemBarStyle.auto(transparent, transparent) { dark }
                enableEdgeToEdge(style, style)
                window.setBackgroundDrawable(ColorDrawable(backgroundColor(dark).toArgb()))
                onDispose {}
            }
            JottyTheme(dark) { JottyNavHost() }
        }
    }
}
