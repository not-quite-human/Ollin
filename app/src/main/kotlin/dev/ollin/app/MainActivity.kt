package dev.ollin.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import dev.ollin.app.ui.OllinApp
import dev.ollin.core.data.settings.SettingsRepository
import dev.ollin.core.designsystem.theme.ContrastLevel
import dev.ollin.core.designsystem.theme.OllinTheme
import dev.ollin.core.model.Contrast
import dev.ollin.core.model.UserSettings
import javax.inject.Inject

// FragmentActivity (a ComponentActivity) because BiometricPrompt needs it.
@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    @Inject lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by settingsRepository.settings.collectAsStateWithLifecycle(initialValue = UserSettings())
            OllinTheme(dynamicColor = settings.dynamicColor, contrast = settings.contrast.toLevel()) {
                OllinApp(versionName = BuildConfig.VERSION_NAME)
            }
        }
    }
}

private fun Contrast.toLevel() =
    when (this) {
        Contrast.STANDARD -> ContrastLevel.STANDARD
        Contrast.MEDIUM -> ContrastLevel.MEDIUM
        Contrast.HIGH -> ContrastLevel.HIGH
    }
