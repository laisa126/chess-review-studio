package studio.chessreview.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowInsetsControllerCompat
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import studio.chessreview.app.ui.ChessReviewApp
import studio.chessreview.app.ui.ChessViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: ChessViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Blend like Chess.com: draw behind the system bars and keep them
        // transparent, so the app background shows through the status bar
        // and the navigation bar instead of a separate painted strip.
        enableEdgeToEdge()
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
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
            background = Color(0xFF232220),
            surface = Color(0xFF332F2B),
            onBackground = Color(0xFFF1F1F1),
            onSurface = Color(0xFFF1F1F1),
            onSurfaceVariant = Color(0xFF969592),
            surfaceVariant = Color(0xFF45413B)
        ),
        typography = ChessTypography(),
        content = content
    )
}

/**
 * Chess.com-style type scale on the system font (the chess.com.design
 * language: heavy, tight headings and numerals for scores/labels),
 * instead of the stock Material/Google text styles.
 */
private fun ChessTypography(): Typography {
    val defaults = Typography()
    return Typography(
        displayLarge = defaults.displayLarge.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
        displayMedium = defaults.displayMedium.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
        displaySmall = defaults.displaySmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
        headlineLarge = defaults.headlineLarge.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
        headlineMedium = defaults.headlineMedium.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
        headlineSmall = defaults.headlineSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.25).sp),
        titleLarge = defaults.titleLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.25).sp),
        titleMedium = defaults.titleMedium.copy(fontWeight = FontWeight.Bold),
        titleSmall = defaults.titleSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp),
        labelLarge = defaults.labelLarge.copy(fontWeight = FontWeight.Bold),
        labelMedium = defaults.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp),
        labelSmall = defaults.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
    )
}
