package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

private val AppDarkColorScheme = darkColorScheme(
    primary = ElegantDarkPrimary,
    onPrimary = ElegantDarkOnPrimary,
    primaryContainer = ElegantDarkPrimary.copy(alpha = 0.15f),
    onPrimaryContainer = ElegantDarkPrimary,
    
    secondary = ElegantDarkSecondary,
    onSecondary = ElegantDarkOnSecondary,
    secondaryContainer = ElegantDarkSecondary.copy(alpha = 0.15f),
    onSecondaryContainer = ElegantDarkSecondary,
    
    background = ElegantDarkBackground,
    onBackground = ElegantDarkTextMain,
    
    surface = ElegantDarkSurface,
    onSurface = ElegantDarkTextMain,
    
    surfaceVariant = ElegantDarkSurfaceVariant,
    onSurfaceVariant = ElegantDarkTextSecondary,
    
    outline = ElegantDarkTextMuted,
    outlineVariant = ElegantDarkBorder,
    
    error = Color(0xFFCF6679),
    onError = Color.Black
)

private val AppLightColorScheme = lightColorScheme(
    primary = StreamOrangePrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE0B2),
    onPrimaryContainer = StreamOrangeTertiary,
    
    secondary = StreamOrangeSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFF3E0),
    onSecondaryContainer = StreamOrangePrimary,
    
    background = Color(0xFFF9FAFC),
    onBackground = Color(0xFF1B1C20),
    
    surface = Color.White,
    onSurface = Color(0xFF1B1C20),
    
    surfaceVariant = Color(0xFFF0F1F5),
    onSurfaceVariant = Color(0xFF43474E),
    
    outline = Color(0xFF73777F),
    outlineVariant = Color(0xFFC3C6CF),
    
    error = Color(0xFFBA1A1A),
    onError = Color.White
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force DarkTheme as default for the immersive media experience!
    dynamicColor: Boolean = false, // Use our finely tuned cinematic colors instead of random overlays
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> AppDarkColorScheme
        else -> AppLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

/**
 * Custom background rendering an immersive slate ambiance
 * layered with elegant dual-curved vector wave ribbons ("desenhos"), glowing radial flares, 
 * and a high-tech micro dot grid structure.
 */
fun Modifier.elegantDarkBackground(): Modifier = this.drawBehind {
    // Solid background charcoal/aubergine canvas
    drawRect(color = Color(0xFF1C1B1F))
    
    // Top right violet ambient sphere glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x3DB29CE4), Color.Transparent),
            center = Offset(size.width * 0.9f, size.height * 0.15f),
            radius = size.width * 0.8f
        ),
        radius = size.width * 0.8f,
        center = Offset(size.width * 0.9f, size.height * 0.15f)
    )
    
    // Bottom left lavender tint sphere glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x2CE8DEF8), Color.Transparent),
            center = Offset(size.width * 0.1f, size.height * 0.85f),
            radius = size.width * 0.9f
        ),
        radius = size.width * 0.9f,
        center = Offset(size.width * 0.1f, size.height * 0.85f)
    )

    // Subtly flowing vector curve paths
    val path1 = Path().apply {
        moveTo(0f, size.height * 0.28f)
        cubicTo(
            size.width * 0.3f, size.height * 0.18f,
            size.width * 0.65f, size.height * 0.38f,
            size.width, size.height * 0.25f
        )
    }
    drawPath(
        path = path1,
        color = Color(0x1AD0BCFF), // Semi-transparent signature primary lavender
        style = Stroke(width = 2.dp.toPx())
    )

    val path2 = Path().apply {
        moveTo(0f, size.height * 0.68f)
        cubicTo(
            size.width * 0.35f, size.height * 0.78f,
            size.width * 0.7f, size.height * 0.58f,
            size.width, size.height * 0.72f
        )
    }
    drawPath(
        path = path2,
        color = Color(0x0DE8DEF8), // Semi-transparent signature secondary active lavender
        style = Stroke(width = 1.5.dp.toPx())
    )
    
    // Technical dot grid mapping throughout layout container
    val colSpacing = 42.dp.toPx()
    val rowSpacing = 42.dp.toPx()
    val cols = (size.width / colSpacing).toInt()
    val rows = (size.height / rowSpacing).toInt()
    for (i in 0..cols) {
        for (j in 0..rows) {
            if (i % 2 == 0 && j % 2 == 0) {
                drawCircle(
                    color = Color(0x0C938F99), // Very muted dots
                    radius = 1.dp.toPx(),
                    center = Offset(i * colSpacing, j * rowSpacing)
                )
            }
        }
    }
}
