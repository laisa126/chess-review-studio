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
            primary = Color(0xFF9CCC65),
            onPrimary = Color(0xFF10231A),
            secondary = Color(0xFFFFD54F),
            background = Color(0xFF111613),
            surface = Color(0xFF1B211D),
            onBackground = Color(0xFFF2F3D5),
            onSurface = Color(0xFFF2F3D5),
            onSurfaceVariant = Color(0xFFB9C4B4)
        ),
        content = content
    )
}
