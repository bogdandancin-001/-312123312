package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.model.EchosphereScene
import com.example.model.OrbPalette
import com.example.ui.theme.AbyssVoid
import com.example.ui.theme.BiolumCyan
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.HairlineGlow
import com.example.ui.theme.RepulsorViolet

@Composable
fun ScenePreviewThumbnail(
    scene: EchosphereScene,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .size(58.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(AbyssVoid)
            .border(1.dp, HairlineGlow, RoundedCornerShape(14.dp))
    ) {
        val w = size.width
        val h = size.height

        scene.wells.forEach { well ->
            val col = if (well.isRepulsor) RepulsorViolet else BiolumCyan
            drawCircle(
                color = col.copy(alpha = 0.25f),
                radius = w * 0.2f,
                center = Offset(well.x * w, well.y * h)
            )
            drawCircle(
                color = col.copy(alpha = 0.8f),
                radius = 2.5.dp.toPx(),
                center = Offset(well.x * w, well.y * h)
            )
        }

        scene.strings.forEach { s ->
            drawLine(
                color = ChampagneGold.copy(alpha = 0.72f),
                start = Offset(s.x1 * w, s.y1 * h),
                end = Offset(s.x2 * w, s.y2 * h),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        scene.nodes.forEach { n ->
            drawCircle(
                color = n.voice.accentColor(),
                radius = (n.radius * w * 0.9f).coerceIn(2.2.dp.toPx(), 5.dp.toPx()),
                center = Offset(n.x * w, n.y * h),
                style = Stroke(width = 1.4.dp.toPx())
            )
        }

        scene.initialOrbs.forEach { o ->
            drawCircle(
                color = OrbPalette.colorFor(o.colorIndex),
                radius = 1.8.dp.toPx(),
                center = Offset(o.x * w, o.y * h)
            )
        }
    }
}
