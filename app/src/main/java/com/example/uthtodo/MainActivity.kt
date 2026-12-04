package com.example.uthtodo

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.uthtodo.data.Appearance
import com.example.uthtodo.data.ReminderTaskId
import com.example.uthtodo.ui.TodoApp
import com.example.uthtodo.ui.theme.UTHTodoTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val reminder = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        reminder.value = if (savedInstanceState == null) intent.getStringExtra(ReminderTaskId)
            else savedInstanceState.getString(ReminderTaskId)
        val model = ViewModelProvider(this)[TodoViewModel::class.java]
        setContent {
            val session by model.session.collectAsStateWithLifecycle()
            val taskFromReminder by reminder.collectAsStateWithLifecycle()
            val dark = when (session.preferences.appearance) {
                Appearance.System -> isSystemInDarkTheme()
                Appearance.Dark -> true
                Appearance.Light -> false
            }
            SideEffect {
                val transparent = android.graphics.Color.TRANSPARENT
                val bars = if (dark) SystemBarStyle.dark(transparent)
                    else SystemBarStyle.light(transparent, android.graphics.Color.BLACK)
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            val systemDensity = LocalDensity.current
            val textScale = session.preferences.textSize.scale
            val textDensity = if (textScale == 1f) systemDensity else Density(
                density = systemDensity.density,
                fontScale = systemDensity.fontScale * textScale
            )
            CompositionLocalProvider(LocalDensity provides textDensity) {
                UTHTodoTheme(darkTheme = dark, accent = session.preferences.accentColor) {
                    TodoApp(
                        model, session, taskFromReminder,
                        consumeReminder = { reminder.value = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        reminder.value = intent.getStringExtra(ReminderTaskId)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(ReminderTaskId, reminder.value)
        super.onSaveInstanceState(outState)
    }
}
