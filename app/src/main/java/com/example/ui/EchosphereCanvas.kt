package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import coil.compose.AsyncImage
import com.example.R
import com.example.model.GravityMode
import com.example.model.OrbPalette
import com.example.model.SymmetryMode
import com.example.model.ToolMode
import com.example.model.VoiceType
import com.example.ui.theme.BiolumCyan
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.FaintStar
import com.example.ui.theme.HairlineGlow
import com.example.ui.theme.RepulsorViolet
import com.example.ui.theme.StarlightIvory
import com.example.viewmodel.WorldSnapshot
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class DragPreview(
    val start: Offset,
    val current: Offset
)

@Composable
fun EchosphereCanvas(
    world: WorldSnapshot,
    toolMode: ToolMode,
    gravityMode: GravityMode,
    symmetryMode: SymmetryMode,
    onAspectChanged: (Float) -> Unit,
    onLaunchOrb: (x: Float, y: Float, vx: Float, vy: Float) -> Unit,
    onTapPlace: (x: Float, y: Float) -> Unit,
    onAddString: (x1: Float, y1: Float, x2: Float, y2: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var dragPreview by remember { mutableStateOf<DragPreview?>(null) }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_echosphere_backdrop)
    } else {
        null
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val aspect = if (constraints.maxWidth > 0) {
            constraints.maxHeight.toFloat() / constraints.maxWidth.toFloat()
        } else {
            1.8f
        }

        LaunchedEffect(aspect) {
            onAspectChanged(aspect)
        }

        AsyncImage(
            model = R.drawable.img_echosphere_backdrop,
            contentDescription = stringResource(R.string.content_desc_backdrop),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(toolMode) {
                    detectTapGestures { offset ->
                        val nx = (offset.x / size.width).coerceIn(0.03f, 0.97f)
                        val ny = (offset.y / size.height).coerceIn(0.09f, 0.89f)
                        when (toolMode) {
                            ToolMode.ORB -> {
                                // Gentle tangential auto-velocity for effortless single taps
                                val dx = nx - 0.5f
                                val dy = (ny - 0.48f) * aspect
                                val dist = hypot(dx, dy).coerceAtLeast(0.05f)
                                val vx = if (gravityMode == GravityMode.ORBIT) {
                                    (-dy / dist) * 0.27f
                                } else if (gravityMode == GravityMode.CASCADE) {
                                    (nx - 0.5f) * 0.14f
                                } else {
                                    cos(dist * 17f) * 0.26f
                                }
                                val vy = if (gravityMode == GravityMode.ORBIT) {
                                    (dx / dist) * 0.27f
                                } else if (gravityMode == GravityMode.CASCADE) {
                                    0.04f
                                } else {
                                    sin(dist * 17f) * 0.26f
                                }
                                onLaunchOrb(nx, ny, vx, vy)
                            }
                            ToolMode.NODE, ToolMode.WELL, ToolMode.ERASE -> {
                                onTapPlace(nx, ny)
                            }
                            ToolMode.STRING -> Unit
                        }
                    }
                }
                .pointerInput(toolMode) {
                    if (toolMode == ToolMode.ORB || toolMode == ToolMode.STRING) {
                        detectDragGestures(
                            onDragStart = { start ->
                                dragPreview = DragPreview(start, start)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                dragPreview = dragPreview?.copy(current = change.position)
                            },
                            onDragCancel = {
                                dragPreview = null
                            },
                            onDragEnd = {
                                val dp = dragPreview
                                dragPreview = null
                                if (dp != null && size.width > 0 && size.height > 0) {
                                    val sx = (dp.start.x / size.width).coerceIn(0.04f, 0.96f)
                                    val sy = (dp.start.y / size.height).coerceIn(0.09f, 0.89f)
                                    val ex = (dp.current.x / size.width).coerceIn(0.04f, 0.96f)
                                    val ey = (dp.current.y / size.height).coerceIn(0.09f, 0.89f)

                                    if (toolMode == ToolMode.ORB) {
                                        // Slingshot: pull back to launch forward, or short tap-drag
                                        val dx = sx - ex
                                        val dy = (sy - ey) * aspect
                                        val dragDist = hypot(dx, dy)
                                        if (dragDist > 0.02f) {
                                            onLaunchOrb(sx, sy, dx * 2.1f, dy * 2.1f)
                                        }
                                    } else if (toolMode == ToolMode.STRING) {
                                        onAddString(sx, sy, ex, ey)
                                    }
                                }
                            }
                        )
                    }
                }
        ) {
            val w = size.width
            val h = size.height

            // 1. Subtle astrolabe grid & symmetry mirrors
            drawAstrolabeGuides(symmetryMode, w, h)

            // 2. Gravity wells
            world.wells.forEach { well ->
                drawGravityWell(
                    cx = well.x * w,
                    cy = well.y * h,
                    radius = w * 0.095f,
                    isRepulsor = well.isRepulsor,
                    phase = well.phase
                )
            }

            // 3. Expanding acoustic ripples
            world.ripples.forEach { r ->
                val color = r.voice.accentColor()
                drawCircle(
                    color = color.copy(alpha = r.alpha * 0.55f),
                    radius = r.radius * w,
                    center = Offset(r.x * w, r.y * h),
                    style = Stroke(width = (2.6f * r.alpha + 0.8f).coerceAtLeast(1f))
                )
            }

            // 4. Harmonic strings
            world.strings.forEach { s ->
                drawHarmonicString(
                    start = Offset(s.x1 * w, s.y1 * h),
                    end = Offset(s.x2 * w, s.y2 * h),
                    vibration = s.vibration,
                    phase = s.vibPhase
                )
            }

            // 5. Resonator nodes
            world.nodes.forEach { n ->
                drawResonatorNode(
                    center = Offset(n.x * w, n.y * h),
                    radius = n.radius * w,
                    voice = n.voice,
                    pulse = n.pulse
                )
            }

            // 6. Spark particles
            world.sparks.forEach { sp ->
                val lifeFrac = (sp.life / sp.maxLife).coerceIn(0f, 1f)
                val color = OrbPalette.colorFor(sp.colorIndex)
                drawCircle(
                    color = color.copy(alpha = lifeFrac * 0.9f),
                    radius = (2.5f + lifeFrac * 3.5f),
                    center = Offset(sp.x * w, sp.y * h)
                )
            }

            // 7. Orbs and tapered luminous trails
            world.orbs.forEach { orb ->
                val baseColor = OrbPalette.colorFor(orb.colorIndex)
                val trail = orb.trail
                if (trail.size >= 2) {
                    for (i in 0 until trail.size - 1) {
                        val frac = 1f - (i.toFloat() / trail.size)
                        drawLine(
                            color = baseColor.copy(alpha = frac * 0.52f),
                            start = Offset(trail[i].x * w, trail[i].y * h),
                            end = Offset(trail[i + 1].x * w, trail[i + 1].y * h),
                            strokeWidth = (orb.radius * w * 1.35f * frac).coerceAtLeast(1.2f),
                            cap = StrokeCap.Round
                        )
                    }
                }
                val center = Offset(orb.x * w, orb.y * h)
                val orbPx = orb.radius * w
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            baseColor.copy(alpha = 0.55f),
                            baseColor.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = orbPx * 3.1f
                    ),
                    radius = orbPx * 3.1f,
                    center = center
                )
                drawCircle(
                    color = baseColor,
                    radius = orbPx,
                    center = center
                )
                drawCircle(
                    color = StarlightIvory,
                    radius = orbPx * 0.45f,
                    center = center
                )
            }

            // 8. Live gesture preview (slingshot or string drawing)
            val dp = dragPreview
            if (dp != null) {
                if (toolMode == ToolMode.ORB) {
                    val launchVec = dp.start - dp.current
                    val targetEnd = dp.start + launchVec * 1.3f
                    drawLine(
                        color = BiolumCyan.copy(alpha = 0.72f),
                        start = dp.start,
                        end = targetEnd,
                        strokeWidth = 3f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                    )
                    drawCircle(
                        color = ChampagneGold.copy(alpha = 0.85f),
                        radius = 12f,
                        center = dp.start,
                        style = Stroke(width = 2.5f)
                    )
                    drawCircle(
                        color = BiolumCyan.copy(alpha = 0.5f),
                        radius = 6f,
                        center = dp.current
                    )
                } else if (toolMode == ToolMode.STRING) {
                    drawLine(
                        color = ChampagneGold.copy(alpha = 0.9f),
                        start = dp.start,
                        end = dp.current,
                        strokeWidth = 4f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(color = StarlightIvory, radius = 6f, center = dp.start)
                    drawCircle(color = StarlightIvory, radius = 6f, center = dp.current)
                }
            }
        }
    }
}

private fun DrawScope.drawAstrolabeGuides(symmetryMode: SymmetryMode, w: Float, h: Float) {
    val cx = w * 0.5f
    val cy = h * 0.48f
    val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 14f))

    drawCircle(
        color = HairlineGlow.copy(alpha = 0.14f),
        radius = w * 0.25f,
        center = Offset(cx, cy),
        style = Stroke(width = 1.2f, pathEffect = dash)
    )
    drawCircle(
        color = HairlineGlow.copy(alpha = 0.10f),
        radius = w * 0.41f,
        center = Offset(cx, cy),
        style = Stroke(width = 1f)
    )

    if (symmetryMode == SymmetryMode.TWO || symmetryMode == SymmetryMode.FOUR) {
        drawLine(
            color = BiolumCyan.copy(alpha = 0.16f),
            start = Offset(cx, h * 0.10f),
            end = Offset(cx, h * 0.86f),
            strokeWidth = 1.2f,
            pathEffect = dash
        )
    }
    if (symmetryMode == SymmetryMode.FOUR) {
        drawLine(
            color = BiolumCyan.copy(alpha = 0.16f),
            start = Offset(w * 0.06f, cy),
            end = Offset(w * 0.94f, cy),
            strokeWidth = 1.2f,
            pathEffect = dash
        )
    }
}

private fun DrawScope.drawGravityWell(
    cx: Float,
    cy: Float,
    radius: Float,
    isRepulsor: Boolean,
    phase: Float
) {
    val color = if (isRepulsor) RepulsorViolet else BiolumCyan
    val pulse = 0.90f + sin(phase) * 0.10f

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                color.copy(alpha = 0.22f),
                color.copy(alpha = 0.05f),
                Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = radius * 1.45f * pulse
        ),
        radius = radius * 1.45f * pulse,
        center = Offset(cx, cy)
    )

    val dash = PathEffect.dashPathEffect(floatArrayOf(18f, 16f), phase * 24f)
    drawCircle(
        color = color.copy(alpha = 0.36f),
        radius = radius * 0.72f * pulse,
        center = Offset(cx, cy),
        style = Stroke(width = 1.5f, pathEffect = dash)
    )
    drawCircle(
        color = color.copy(alpha = 0.65f),
        radius = 8f,
        center = Offset(cx, cy),
        style = Stroke(width = 2f)
    )
    drawCircle(
        color = StarlightIvory.copy(alpha = 0.85f),
        radius = 3f,
        center = Offset(cx, cy)
    )
}

private fun DrawScope.drawHarmonicString(
    start: Offset,
    end: Offset,
    vibration: Float,
    phase: Float
) {
    val mid = Offset((start.x + end.x) * 0.5f, (start.y + end.y) * 0.5f)
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    val nx = -dy / len
    val ny = dx / len
    val amp = vibration * 26f * sin(phase)
    val ctrl = Offset(mid.x + nx * amp, mid.y + ny * amp)

    val path = Path().apply {
        moveTo(start.x, start.y)
        quadraticTo(ctrl.x, ctrl.y, end.x, end.y)
    }

    val glowColor = if (vibration > 0.1f) ChampagneGold else FaintStar
    drawPath(
        path = path,
        color = glowColor.copy(alpha = (0.28f + vibration * 0.45f).coerceAtMost(0.85f)),
        style = Stroke(width = 8f + vibration * 8f, cap = StrokeCap.Round)
    )
    drawPath(
        path = path,
        color = ChampagneGold.copy(alpha = (0.65f + vibration * 0.35f).coerceAtMost(1f)),
        style = Stroke(width = 2.6f, cap = StrokeCap.Round)
    )

    // Metallic pins
    listOf(start, end).forEach { pt ->
        drawCircle(color = ChampagneGold, radius = 6.5f, center = pt)
        drawCircle(color = StarlightIvory, radius = 2.8f, center = pt)
    }
}

private fun DrawScope.drawResonatorNode(
    center: Offset,
    radius: Float,
    voice: VoiceType,
    pulse: Float
) {
    val color = voice.accentColor()
    val r = radius * (1f + pulse * 0.22f)

    // Outer resonant glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                color.copy(alpha = 0.24f + pulse * 0.42f),
                color.copy(alpha = 0.04f),
                Color.Transparent
            ),
            center = center,
            radius = r * 2.1f
        ),
        radius = r * 2.1f,
        center = center
    )

    when (voice) {
        VoiceType.BELL -> {
            drawCircle(
                color = color.copy(alpha = 0.18f + pulse * 0.30f),
                radius = r,
                center = center
            )
            drawCircle(
                color = color.copy(alpha = 0.85f),
                radius = r,
                center = center,
                style = Stroke(width = 2.4f)
            )
            drawCircle(
                color = color.copy(alpha = 0.55f),
                radius = r * 0.58f,
                center = center,
                style = Stroke(width = 1.4f)
            )
            drawCircle(
                color = StarlightIvory.copy(alpha = 0.9f),
                radius = r * 0.18f,
                center = center
            )
        }

        VoiceType.CRYSTAL -> {
            val diamond = Path().apply {
                moveTo(center.x, center.y - r * 1.12f)
                lineTo(center.x + r * 0.94f, center.y)
                lineTo(center.x, center.y + r * 1.12f)
                lineTo(center.x - r * 0.94f, center.y)
                close()
            }
            drawPath(
                path = diamond,
                color = color.copy(alpha = 0.20f + pulse * 0.34f)
            )
            drawPath(
                path = diamond,
                color = color.copy(alpha = 0.92f),
                style = Stroke(width = 2.2f)
            )
            drawCircle(
                color = StarlightIvory.copy(alpha = 0.95f),
                radius = r * 0.22f,
                center = center
            )
        }

        VoiceType.MARIMBA -> {
            val hex = Path().apply {
                for (i in 0..5) {
                    val a = (PI / 3.0 * i - PI / 6.0).toFloat()
                    val px = center.x + cos(a) * r
                    val py = center.y + sin(a) * r
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            drawPath(
                path = hex,
                color = color.copy(alpha = 0.20f + pulse * 0.32f)
            )
            drawPath(
                path = hex,
                color = color.copy(alpha = 0.88f),
                style = Stroke(width = 2.2f)
            )
            drawCircle(
                color = color.copy(alpha = 0.9f),
                radius = r * 0.28f,
                center = center
            )
        }

        VoiceType.BASS -> {
            drawCircle(
                color = color.copy(alpha = 0.16f + pulse * 0.35f),
                radius = r,
                center = center
            )
            drawCircle(
                color = color.copy(alpha = 0.92f),
                radius = r,
                center = center,
                style = Stroke(width = 3.8f)
            )
            drawCircle(
                color = color.copy(alpha = 0.50f),
                radius = r * 0.66f,
                center = center,
                style = Stroke(width = 2.0f)
            )
            drawCircle(
                color = StarlightIvory.copy(alpha = 0.82f),
                radius = r * 0.24f,
                center = center
            )
        }
    }
}
