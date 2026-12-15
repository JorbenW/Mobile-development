package edu.ap.savebite.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = Tomato,
    onPrimary = Color.White,
    // The container colors are used by dialogs, menus and pickers;
    // without them Material falls back on its default purple
    primaryContainer = Mustard,
    onPrimaryContainer = Ink,
    secondary = Mustard,
    onSecondary = Ink,
    secondaryContainer = Mustard,
    onSecondaryContainer = Ink,
    tertiary = Mustard,
    onTertiary = Ink,
    tertiaryContainer = Mustard,
    onTertiaryContainer = Ink,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Cream,
    surfaceContainer = Cream,
    surfaceContainerHigh = Cream,
    surfaceContainerHighest = CreamDark,
    background = Cream,
    onBackground = Ink,
    surface = Cream,
    onSurface = Ink,
    surfaceVariant = Color.White,
    onSurfaceVariant = Slate,
    outline = Ink,
    // The hard shadow from the wireframes
    outlineVariant = Ink,
    // The bottom bar: dark in both themes
    inverseSurface = Ink,
    inverseOnSurface = Cream,
    error = Tomato,
    onError = Color.White,
    errorContainer = ErrorBackground,
    onErrorContainer = ErrorText
)

/** Same roles as [LightColorScheme]; mustard with ink on it stays the same in both themes. */
private val DarkColorScheme = darkColorScheme(
    primary = TomatoLight,
    onPrimary = Night,
    primaryContainer = Mustard,
    onPrimaryContainer = Ink,
    secondary = Mustard,
    onSecondary = Ink,
    secondaryContainer = Mustard,
    onSecondaryContainer = Ink,
    tertiary = Mustard,
    onTertiary = Ink,
    tertiaryContainer = Mustard,
    onTertiaryContainer = Ink,
    surfaceContainerLowest = NightCard,
    surfaceContainerLow = NightCard,
    surfaceContainer = NightCard,
    surfaceContainerHigh = NightRaised,
    surfaceContainerHighest = NightHighest,
    background = Night,
    onBackground = Cream,
    surface = Night,
    onSurface = Cream,
    surfaceVariant = NightCard,
    onSurfaceVariant = NightSlate,
    outline = NightBorder,
    outlineVariant = NightShadow,
    inverseSurface = NightRaised,
    inverseOnSurface = Cream,
    error = TomatoLight,
    onError = Night,
    errorContainer = NightErrorBackground,
    onErrorContainer = NightErrorText
)

private val SaveBiteShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

/** Light or dark (G4); MainActivity passes the choice of the user in Profiel. */
@Composable
fun SaveBiteTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        shapes = SaveBiteShapes,
        content = content
    )
}
