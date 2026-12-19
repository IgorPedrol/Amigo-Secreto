package br.com.amigosecreto.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Paleta natalina: #386641, #6A994E, #A7C957, #F2E8CF, #DA2C38
// Aplicada com a regra 60-30-10 sobre fundo branco limpo (padrão Play Store)
val HunterGreen = Color(0xFF386641)
val MossGreen = Color(0xFF6A994E)
val SageLeaf = Color(0xFFA7C957)
val WarmCream = Color(0xFFF2E8CF)
val BerryRed = Color(0xFFDA2C38)

private val PureWhite = Color(0xFFFFFFFF)
private val SoftSurface = Color(0xFFF7F8F5)
private val SoftSageChip = Color(0xFFEEF5E6)
private val DeepInk = Color(0xFF1C2B20)
private val MutedInk = Color(0xFF5C6F60)
private val SoftOutline = Color(0xFFD8E0D4)

private val LightChristmasColorScheme = lightColorScheme(
    primary = BerryRed,
    onPrimary = PureWhite,
    primaryContainer = WarmCream,
    onPrimaryContainer = HunterGreen,
    secondary = HunterGreen,
    onSecondary = PureWhite,
    secondaryContainer = SoftSageChip,
    onSecondaryContainer = DeepInk,
    tertiary = MossGreen,
    onTertiary = PureWhite,
    background = PureWhite,
    onBackground = DeepInk,
    surface = SoftSurface,
    onSurface = DeepInk,
    surfaceVariant = SoftSageChip,
    onSurfaceVariant = MutedInk,
    outline = SoftOutline,
    outlineVariant = Color(0xFFE7ECE4),
    error = BerryRed,
    onError = PureWhite
)

@Composable
fun AmigoSecretoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightChristmasColorScheme,
        content = content
    )
}
