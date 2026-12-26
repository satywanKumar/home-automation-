package `in`.sribstech.bluetoothhomeautomation.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SbsDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = IceWhite,
    primaryContainer = DeepBlueContainer,
    onPrimaryContainer = ElectricBlueLight,
    secondary = CyberCyan,
    onSecondary = ObsidianBackground,
    secondaryContainer = DeepCyanContainer,
    onSecondaryContainer = CyberCyanSoft,
    tertiary = ConnectedEmerald,
    onTertiary = ObsidianBackground,
    tertiaryContainer = ConnectedEmeraldContainer,
    onTertiaryContainer = ConnectedEmerald,
    background = ObsidianBackground,
    onBackground = IceWhite,
    surface = DeepNavySurface,
    onSurface = IceWhite,
    surfaceVariant = SlateCardSurface,
    onSurfaceVariant = MistGray,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = DeepNavySurface,
    surfaceContainer = SlateCardSurface,
    surfaceContainerHigh = SlateCardElevated,
    surfaceContainerHighest = SlateCardElevated,
    outline = SlateBorderSubtle,
    outlineVariant = SlateBorderActive,
    error = DangerRed,
    onError = IceWhite,
    errorContainer = DangerRedContainer,
    onErrorContainer = DangerRed
)

@Immutable
data class SbsExtendedColors(
    val connected: Color = ConnectedEmerald,
    val connectedContainer: Color = ConnectedEmeraldContainer,
    val warning: Color = WarningAmber,
    val warningContainer: Color = WarningAmberContainer,
    val unknown: Color = UnknownSlate,
    val unknownContainer: Color = UnknownSlateContainer,
    val mutedText: Color = MutedBlueGray,
    val disabledSurface: Color = DisabledSurface,
    val disabledContent: Color = DisabledContent,
    val cardBorder: Color = SlateBorderSubtle,
    val cardBorderActive: Color = SlateBorderActive,
    val cyanGlow: Color = CyberCyan
)

val LocalSbsColors = staticCompositionLocalOf { SbsExtendedColors() }

private val SbsShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SbsHomeAutomationTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalSbsColors provides SbsExtendedColors()
    ) {
        MaterialTheme(
            colorScheme = SbsDarkColorScheme,
            typography = SbsTypography,
            shapes = SbsShapes,
            content = content
        )
    }
}
