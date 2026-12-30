package com.example.seigenlock.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.seigenlock.R
import com.example.seigenlock.ui.theme.SeigenTheme

private const val MARK_LEFT = 112f
private const val MARK_TOP = 64f
private const val MARK_WIDTH = 288f
private const val MARK_HEIGHT = 392f

@Composable
fun SeigenLogoMark(
    modifier: Modifier = Modifier,
    width: Dp = 66.dp,
    showGlow: Boolean = false,
    forceMonochrome: Boolean = false
) {
    val colors = SeigenTheme.colors
    val height = width * (MARK_HEIGHT / MARK_WIDTH)
    val useMono = forceMonochrome || width < 28.dp
    val description = stringResource(R.string.cd_logo)

    val lockBodyPath = remember {
        Path().apply {
            moveTo(196f, 262f)
            lineTo(154f, 262f)
            cubicTo(139.33f, 262f, 132f, 269.33f, 132f, 284f)
            lineTo(132f, 406f)
            cubicTo(132f, 426f, 142f, 436f, 162f, 436f)
            lineTo(350f, 436f)
            cubicTo(370f, 436f, 380f, 426f, 380f, 406f)
            lineTo(380f, 284f)
            cubicTo(380f, 269.33f, 372.67f, 262f, 358f, 262f)
            lineTo(316f, 262f)
        }
    }

    val shacklePath = remember {
        Path().apply {
            moveTo(326f, 216f)
            cubicTo(337f, 202f, 342f, 185f, 342f, 166f)
            cubicTo(342f, 118.5f, 303.5f, 80f, 256f, 80f)
            cubicTo(208.5f, 80f, 170f, 118.5f, 170f, 166f)
            cubicTo(170f, 212f, 214f, 224f, 256f, 262f)
            cubicTo(298f, 300f, 322f, 312f, 322f, 338f)
            cubicTo(322f, 369f, 292.5f, 394f, 256f, 394f)
            cubicTo(219.5f, 394f, 190f, 369f, 190f, 338f)
            cubicTo(190f, 312f, 204f, 298f, 222f, 292f)
        }
    }

    val keyholePath = remember {
        Path().apply {
            moveTo(256f, 320f)
            cubicTo(263.8f, 320f, 270f, 326.2f, 270f, 334f)
            cubicTo(270f, 338.8f, 267.5f, 343f, 263.6f, 345.4f)
            lineTo(266.6f, 364.5f)
            cubicTo(267f, 367f, 265f, 369f, 262.5f, 369f)
            lineTo(249.5f, 369f)
            cubicTo(247f, 369f, 245f, 367f, 245.4f, 364.5f)
            lineTo(248.4f, 345.4f)
            cubicTo(244.5f, 343f, 242f, 338.8f, 242f, 334f)
            cubicTo(242f, 326.2f, 248.2f, 320f, 256f, 320f)
            close()
        }
    }

    Canvas(
        modifier = modifier
            .size(width = width, height = height)
            .semantics { contentDescription = description }
    ) {
        if (showGlow) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.accentCyan.copy(alpha = if (colors.isDark) 0.22f else 0.14f),
                        colors.brandPrimary.copy(alpha = if (colors.isDark) 0.10f else 0.05f),
                        Color.Transparent
                    ),
                    center = Offset(size.width / 2f, size.height * 0.45f),
                    radius = size.maxDimension * 1.15f
                ),
                radius = size.maxDimension * 1.15f,
                center = Offset(size.width / 2f, size.height * 0.45f)
            )
        }

        val scaleX = size.width / MARK_WIDTH
        val scaleY = size.height / MARK_HEIGHT

        withTransform({
            scale(scaleX, scaleY, pivot = Offset.Zero)
            translate(left = -MARK_LEFT, top = -MARK_TOP)
        }) {
            val bodyBrush = when {
                useMono -> Brush.linearGradient(listOf(colors.textPrimary, colors.textPrimary))
                colors.isDark -> Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFFFFF), Color(0xFFCBD5E1)),
                    startY = 262f,
                    endY = 436f
                )
                else -> Brush.linearGradient(listOf(Color(0xFF0F172A), Color(0xFF0F172A)))
            }

            val shackleBrush = when {
                useMono -> Brush.linearGradient(listOf(colors.textPrimary, colors.textPrimary))
                colors.isDark -> Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF38BDF8),
                        0.55f to Color(0xFF6366F1),
                        1.0f to Color(0xFFA855F7)
                    ),
                    start = Offset(195f, 80f),
                    end = Offset(317f, 394f)
                )
                else -> Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF0284C7),
                        0.60f to Color(0xFF4F46E5),
                        1.0f to Color(0xFF7C3AED)
                    ),
                    start = Offset(195f, 80f),
                    end = Offset(317f, 394f)
                )
            }

            val keyholeBrush = when {
                useMono -> Brush.linearGradient(listOf(colors.textPrimary, colors.textPrimary))
                colors.isDark -> Brush.verticalGradient(
                    colors = listOf(Color(0xFF38BDF8), Color(0xFF818CF8)),
                    startY = 320f,
                    endY = 369f
                )
                else -> Brush.linearGradient(listOf(Color(0xFF4F46E5), Color(0xFF4F46E5)))
            }

            drawPath(
                path = lockBodyPath,
                brush = bodyBrush,
                style = Stroke(width = 24f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = shacklePath,
                brush = shackleBrush,
                style = Stroke(width = 26f, cap = StrokeCap.Butt, join = StrokeJoin.Round)
            )
            drawPath(path = keyholePath, brush = keyholeBrush)
        }
    }
}
