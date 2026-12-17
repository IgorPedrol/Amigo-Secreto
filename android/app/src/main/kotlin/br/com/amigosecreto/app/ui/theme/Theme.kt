package br.com.amigosecreto.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Paleta natalina escolhida: #386641, #6A994E, #A7C957, #F2E8CF, #DA2C38
val HunterGreen = Color(0xFF386641)
val HunterGreenDark = Color(0xFF26472D)
val MossGreen = Color(0xFF6A994E)
val SageLeaf = Color(0xFFA7C957)
val WarmCream = Color(0xFFF2E8CF)
val BerryRed = Color(0xFFDA2C38)
val MutedCream = Color(0xFFD5CCB5)

private val ChristmasColorScheme = darkColorScheme(
    primary = BerryRed,
    onPrimary = WarmCream,
    primaryContainer = MossGreen,
    onPrimaryContainer = WarmCream,
    secondary = SageLeaf,
    onSecondary = HunterGreenDark,
    secondaryContainer = Color(0xFF477847),
    onSecondaryContainer = WarmCream,
    tertiary = SageLeaf,
    onTertiary = HunterGreenDark,
    background = HunterGreenDark,
    onBackground = WarmCream,
    surface = HunterGreen,
    onSurface = WarmCream,
    surfaceVariant = Color(0xFF477847),
    onSurfaceVariant = MutedCream,
    outline = MossGreen,
    error = Color(0xFFFF9AA2),
    onError = Color(0xFF4A0A10)
)

@Composable
fun AmigoSecretoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ChristmasColorScheme,
        content = content
    )
}
