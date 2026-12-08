package com.example.snakegame.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.example.snakegame.model.AppTheme

private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40
)

// Monochromatyczny motyw Nokia 3310 (ściśle dwa kolory)
private val NokiaColorScheme = lightColorScheme(
    primary = NokiaDarkPixel,
    onPrimary = NokiaGreenBackground,
    primaryContainer = NokiaDarkPixel,
    onPrimaryContainer = NokiaGreenBackground,
    secondary = NokiaDarkPixel,
    onSecondary = NokiaGreenBackground,
    secondaryContainer = NokiaDarkPixel,
    onSecondaryContainer = NokiaGreenBackground,
    background = NokiaGreenBackground,
    onBackground = NokiaDarkPixel,
    surface = NokiaGreenBackground,
    onSurface = NokiaDarkPixel,
    surfaceVariant = NokiaGreenBackground,
    onSurfaceVariant = NokiaDarkPixel,
    outline = NokiaDarkPixel,
    outlineVariant = NokiaDarkPixel,
    error = NokiaDarkPixel,
    onError = NokiaGreenBackground,
    errorContainer = NokiaDarkPixel,
    onErrorContainer = NokiaGreenBackground
)

@Composable
fun SnakeGameTheme(
    appTheme: AppTheme = AppTheme.DARK,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when (appTheme) {
        AppTheme.NOKIA -> NokiaColorScheme
        AppTheme.LIGHT -> {
            if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                dynamicLightColorScheme(context)
            } else {
                LightColorScheme
            }
        }
        AppTheme.DARK -> {
            if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                dynamicDarkColorScheme(context)
            } else {
                DarkColorScheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
