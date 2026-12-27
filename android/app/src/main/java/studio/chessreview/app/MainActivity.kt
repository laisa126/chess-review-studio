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
            primary = Color(0xFF81B64C),
            onPrimary = Color(0xFFFFFFFF),
            secondary = Color(0xFFF7C631),
            background = Color(0xFF24221F),
            surface = Color(0xFF332F2B),
            onBackground = Color(0xFFF1F1F1),
            onSurface = Color(0xFFF1F1F1),
            onSurfaceVariant = Color(0xFF969592),
            surfaceVariant = Color(0xFF45413B)
        ),
        content = content
    )
}
