package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BiolumCyan
import com.example.ui.theme.ChampagneGold

@Composable
fun WaveformRibbon(
    samples: FloatArray,
    muted: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(22.dp)
    ) {
        val midY = size.height * 0.5f
        val count = samples.size
        if (count < 2) return@Canvas

        val path = Path()
        val stepX = size.width / (count - 1)
        val ampScale = if (muted) 0f else size.height * 0.44f

        for (i in 0 until count) {
            val x = i * stepX
            val y = midY - samples[i].coerceIn(-1f, 1f) * ampScale
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        drawPath(
            path = path,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    BiolumCyan.copy(alpha = if (muted) 0.18f else 0.72f),
                    ChampagneGold.copy(alpha = if (muted) 0.18f else 0.92f),
                    BiolumCyan.copy(alpha = if (muted) 0.18f else 0.72f)
                )
            ),
            style = Stroke(width = 2.2f, cap = StrokeCap.Round)
        )
    }
}
