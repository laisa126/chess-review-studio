package studio.chessreview.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import studio.chessreview.app.ui.ChessReviewApp
import studio.chessreview.app.ui.ChessViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: ChessViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ChessReviewStudioTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ChessReviewApp(viewModel)
                }
            }
        }
    }
}

@Composable
private fun ChessReviewStudioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFF2B8F66),
            onPrimary = Color(0xFFFFFFFF),
            secondary = Color(0xFF9BE5C3),
            background = Color(0xFF101822),
            surface = Color(0xFF172330),
            onBackground = Color(0xFFE4EDF5),
            onSurface = Color(0xFFE4EDF5),
            onSurfaceVariant = Color(0xFFAFC0CE),
            surfaceVariant = Color(0xFF304454)
        ),
        content = content
    )
}
