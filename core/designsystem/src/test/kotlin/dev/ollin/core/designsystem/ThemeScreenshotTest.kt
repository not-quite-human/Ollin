package dev.ollin.core.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import dev.ollin.core.designsystem.theme.OllinTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// Robolectric needs Java 21 for SDK 35+; CI runs JDK 17.
@Config(sdk = [34], qualifiers = "w360dp-h200dp-xxhdpi")
class ThemeScreenshotTest {
    @Test fun themeSample() =
        listOf(false, true).forEach { dark ->
            captureRoboImage("src/test/snapshots/theme_${if (dark) "dark" else "light"}.png") {
                OllinTheme(darkTheme = dark) {
                    Surface {
                        Column(Modifier.padding(16.dp)) {
                            Text("Ollin", style = MaterialTheme.typography.titleMedium)
                            Text("320 / 500", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
}
