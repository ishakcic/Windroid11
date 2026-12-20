package com.personal.windroid11.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import com.personal.windroid11.model.WallpaperStyle

@Composable
fun DesktopWallpaper(
    style: WallpaperStyle,
    modifier: Modifier = Modifier
) {
    val (bgColors, outerPetal, innerPetal, highlightPetal) = when (style) {
        WallpaperStyle.BLOOM_DARK -> Quad(
            listOf(Color(0xFF040B1A), Color(0xFF081A38), Color(0xFF050E22)),
            listOf(Color(0xFF003B8E), Color(0xFF0078D4), Color(0xFF0A2463)),
            listOf(Color(0xFF1982C4), Color(0xFF4CC9F0), Color(0xFF00509D)),
            listOf(Color(0xFF80EDFF).copy(alpha = 0.55f), Color(0xFF0078D4).copy(alpha = 0.1f))
        )
        WallpaperStyle.BLOOM_LIGHT -> Quad(
            listOf(Color(0xFFBDDCFA), Color(0xFFDCEEFF), Color(0xFFA9D6FA)),
            listOf(Color(0xFF0078D4), Color(0xFF56B4F9), Color(0xFF1D65C1)),
            listOf(Color(0xFF72C6FF), Color(0xFFC2E7FF), Color(0xFF2B88D8)),
            listOf(Color.White.copy(alpha = 0.65f), Color(0xFF60CDFF).copy(alpha = 0.2f))
        )
        WallpaperStyle.SUNSET_GLASS -> Quad(
            listOf(Color(0xFF160824), Color(0xFF3E103F), Color(0xFF1A0B2E)),
            listOf(Color(0xFF900C3F), Color(0xFFFF5733), Color(0xFF581845)),
            listOf(Color(0xFFFF5733), Color(0xFFFFC300), Color(0xFFC70039)),
            listOf(Color(0xFFFFE066).copy(alpha = 0.5f), Color.Transparent)
        )
        WallpaperStyle.MINIMAL_SLATE -> Quad(
            listOf(Color(0xFF101318), Color(0xFF1A2029), Color(0xFF0E1115)),
            listOf(Color(0xFF253242), Color(0xFF3A4F68), Color(0xFF1C2632)),
            listOf(Color(0xFF3D5A80), Color(0xFF60CDFF).copy(alpha = 0.45f), Color(0xFF293241)),
            listOf(Color(0xFF98C1D9).copy(alpha = 0.35f), Color.Transparent)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.linearGradient(colors = bgColors))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.50f
            val cy = h * 0.46f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(outerPetal[1].copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = w * 0.65f
                ),
                center = Offset(cx, cy),
                radius = w * 0.65f
            )

            val outerPath = Path().apply {
                moveTo(cx - w * 0.36f, cy + h * 0.14f)
                cubicTo(
                    cx - w * 0.42f, cy - h * 0.22f,
                    cx + w * 0.04f, cy - h * 0.34f,
                    cx + w * 0.36f, cy - h * 0.10f
                )
                cubicTo(
                    cx + w * 0.44f, cy + h * 0.20f,
                    cx + w * 0.08f, cy + h * 0.30f,
                    cx - w * 0.36f, cy + h * 0.14f
                )
                close()
            }
            drawPath(
                path = outerPath,
                brush = Brush.linearGradient(
                    colors = outerPetal,
                    start = Offset(cx - w * 0.35f, cy - h * 0.25f),
                    end = Offset(cx + w * 0.35f, cy + h * 0.25f)
                )
            )

            val innerPath = Path().apply {
                moveTo(cx - w * 0.22f, cy + h * 0.06f)
                cubicTo(
                    cx - w * 0.28f, cy - h * 0.18f,
                    cx + w * 0.10f, cy - h * 0.24f,
                    cx + w * 0.26f, cy - h * 0.02f
                )
                cubicTo(
                    cx + w * 0.30f, cy + h * 0.16f,
                    cx - w * 0.02f, cy + h * 0.22f,
                    cx - w * 0.22f, cy + h * 0.06f
                )
                close()
            }
            drawPath(
                path = innerPath,
                brush = Brush.linearGradient(
                    colors = innerPetal,
                    start = Offset(cx - w * 0.22f, cy - h * 0.20f),
                    end = Offset(cx + w * 0.28f, cy + h * 0.20f)
                )
            )

            val foldPath = Path().apply {
                moveTo(cx - w * 0.10f, cy + h * 0.02f)
                cubicTo(
                    cx - w * 0.12f, cy - h * 0.14f,
                    cx + w * 0.14f, cy - h * 0.15f,
                    cx + w * 0.18f, cy + h * 0.04f
                )
                cubicTo(
                    cx + w * 0.08f, cy + h * 0.12f,
                    cx - w * 0.05f, cy + h * 0.10f,
                    cx - w * 0.10f, cy + h * 0.02f
                )
                close()
            }
            drawPath(
                path = foldPath,
                brush = Brush.linearGradient(
                    colors = highlightPetal,
                    start = Offset(cx, cy - h * 0.14f),
                    end = Offset(cx + w * 0.15f, cy + h * 0.10f)
                )
            )
        }
    }
}

private data class Quad<T>(val a: T, val b: T, val c: T, val d: T)
