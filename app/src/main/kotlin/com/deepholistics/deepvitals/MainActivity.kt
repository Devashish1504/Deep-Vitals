package com.deepholistics.deepvitals

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import android.util.Log
import com.deepholistics.deepvitals.presentation.navigation.DeepVitalsNavGraph
import com.deepholistics.deepvitals.ui.theme.DeepVitalsTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @javax.inject.Inject
    lateinit var preferencesManager: com.deepholistics.deepvitals.data.local.preferences.PreferencesManager

    @javax.inject.Inject
    lateinit var healthRepository: com.deepholistics.deepvitals.domain.repository.HealthRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Security check for API Key loading
        val apiKey = BuildConfig.ANTHROPIC_API_KEY
        Log.d("APIKeyCheck", "Key loaded: ${apiKey.take(8)}...")

        // Edge-to-edge display
        WindowCompat.setDecorFitsSystemWindows(window, false)

        // One-time cleanup
        MainScope().launch {
            healthRepository.cleanupCorruptedSleep()
        }

        setContent {
            val isDarkMode by preferencesManager.isDarkMode.collectAsState(initial = true)
            
            DeepVitalsTheme(darkTheme = isDarkMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    DeepVitalsNavGraph()
                }
            }
        }
    }
}
