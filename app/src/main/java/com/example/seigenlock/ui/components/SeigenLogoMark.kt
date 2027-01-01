package com.example.seigenlock.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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

    val bodyColor = if (useMono) colors.onSurface else colors.logoBody
    val shackleColor = if (useMono) colors.onSurface else colors.logoShackle
    val keyholeColor = if (useMono) colors.onSurface else colors.accentJade

    Canvas(
        modifier = modifier
            .size(width = width, height = height)
            .semantics { contentDescription = description }
    ) {
        val scaleX = size.width / MARK_WIDTH
        val scaleY = size.height / MARK_HEIGHT

        withTransform({
            scale(scaleX, scaleY, pivot = Offset.Zero)
            translate(left = -MARK_LEFT, top = -MARK_TOP)
        }) {
            drawPath(
                path = lockBodyPath,
                color = bodyColor,
                style = Stroke(width = 24f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = shacklePath,
                color = shackleColor,
                style = Stroke(width = 26f, cap = StrokeCap.Butt, join = StrokeJoin.Round)
            )
            drawPath(path = keyholePath, color = keyholeColor)
        }
    }
}
