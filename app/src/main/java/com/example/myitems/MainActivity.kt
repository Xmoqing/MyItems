package com.example.myitems

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.myitems.theme.MyItemsTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    enableEdgeToEdge()
    setContent {
      val context = LocalContext.current
      val prefs = remember { context.getSharedPreferences("settings_prefs", Context.MODE_PRIVATE) }
      var isDarkTheme by remember { mutableStateOf(prefs.getBoolean("is_dark_theme", true)) }

      // Listen to preference changes dynamically
      DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
          if (key == "is_dark_theme") {
            isDarkTheme = prefs.getBoolean("is_dark_theme", true)
          }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
          prefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
      }

      MyItemsTheme(darkTheme = isDarkTheme) {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background
        ) {
          MainNavigation()
        }
      }
    }
  }
}
