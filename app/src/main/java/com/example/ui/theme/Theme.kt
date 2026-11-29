package com.example.ui.theme

import android.app.Activity
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private fun blendColors(color1: Color, color2: Color, ratio: Float): Color {
    val r = color1.red * (1 - ratio) + color2.red * ratio
    val g = color1.green * (1 - ratio) + color2.green * ratio
    val b = color1.blue * (1 - ratio) + color2.blue * ratio
    val a = color1.alpha * (1 - ratio) + color2.alpha * ratio
    return Color(red = r, green = g, blue = b, alpha = a)
}

// Fallback Dark Color Scheme
private val FallbackDarkColorScheme = darkColorScheme(
    primary = Color(0xFFD0BCFF), // Lavender Primary
    onPrimary = Color(0xFF381E72),
    primaryContainer = Color(0xFF4F378B),
    onPrimaryContainer = Color(0xFFEADDFF),
    secondary = Color(0xFFEFB8C8), // Rose Tertiary as Secondary Accent
    onSecondary = Color(0xFF492532),
    secondaryContainer = Color(0xFF633B48),
    onSecondaryContainer = Color(0xFFFFD8E4),
    tertiary = Color(0xFFEFB8C8),
    onTertiary = Color(0xFF492532),
    background = Color(0xFF0C0B0F), // Very Dark Background
    onBackground = Color(0xFFE6E1E5),
    surface = Color(0xFF25232A), // Lighter Surface
    onSurface = Color(0xFFE6E1E5),
    surfaceVariant = Color(0xFF49454F),
    onSurfaceVariant = Color(0xFFCAC4D0),
    outline = Color(0xFF938F99),
    outlineVariant = Color(0xFF49454F)
)

// Fallback Light Color Scheme
private val FallbackLightColorScheme = lightColorScheme(
    primary = Color(0xFF6750A4),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEADDFF),
    onPrimaryContainer = Color(0xFF21005D),
    secondary = Color(0xFF7D5260), // Rose Tertiary as Secondary Accent
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFD8E4),
    onSecondaryContainer = Color(0xFF31111D),
    tertiary = Color(0xFF7D5260),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFEDE9F3), // Darker Light Background
    onBackground = Color(0xFF1C1B1F),
    surface = Color(0xFFFFFFFF), // Lighter Surface
    onSurface = Color(0xFF1C1B1F),
    surfaceVariant = Color(0xFFE7E0EC),
    onSurfaceVariant = Color(0xFF49454F),
    outline = Color(0xFF79747E),
    outlineVariant = Color(0xFFCAC4D0)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    squaredUi: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val useDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colorScheme = when {
        useDynamicColor && darkTheme -> {
            val dynamicScheme = dynamicDarkColorScheme(context)
            val darkerBg = blendColors(dynamicScheme.background, Color.Black, 0.4f)
            val lighterSurface = blendColors(dynamicScheme.surface, Color.White, 0.08f)
            val lighterSurfaceVariant = blendColors(dynamicScheme.surfaceVariant, Color.White, 0.08f)
            dynamicScheme.copy(
                primary = dynamicScheme.primary,
                secondary = dynamicScheme.tertiary, // Combined system tertiary as secondary accent
                tertiary = dynamicScheme.tertiary,
                background = darkerBg,
                surface = lighterSurface,
                surfaceVariant = lighterSurfaceVariant,
                onBackground = dynamicScheme.onBackground,
                onSurface = dynamicScheme.onSurface,
                onSurfaceVariant = dynamicScheme.onSurfaceVariant
            )
        }
        useDynamicColor && !darkTheme -> {
            val dynamicScheme = dynamicLightColorScheme(context)
            val darkerBg = blendColors(dynamicScheme.background, dynamicScheme.primary, 0.08f)
            val lighterSurface = Color.White
            val lighterSurfaceVariant = blendColors(Color.White, dynamicScheme.primary, 0.04f)
            dynamicScheme.copy(
                primary = dynamicScheme.primary,
                secondary = dynamicScheme.tertiary, // Combined system tertiary as secondary accent
                tertiary = dynamicScheme.tertiary,
                background = darkerBg,
                surface = lighterSurface,
                surfaceVariant = lighterSurfaceVariant,
                onBackground = dynamicScheme.onBackground,
                onSurface = dynamicScheme.onSurface,
                onSurfaceVariant = dynamicScheme.onSurfaceVariant
            )
        }
        darkTheme -> FallbackDarkColorScheme
        else -> FallbackLightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val context = view.context
            val activity = context as? Activity ?: (context as? ContextWrapper)?.baseContext as? Activity
            activity?.window?.let { window ->
                window.navigationBarColor = Color.Transparent.toArgb()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                }
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    val shapes = if (squaredUi) SquaredShapes else MaterialTheme.shapes

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = shapes,
        content = content
    )
}


