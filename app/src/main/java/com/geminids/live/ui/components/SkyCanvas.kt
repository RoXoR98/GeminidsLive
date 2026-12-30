package com.geminids.live.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.geminids.live.astronomy.HorizontalCoord
import com.geminids.live.astronomy.SkyMath
import com.geminids.live.ui.theme.LocalPalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class ViewMode {
    SKY,
    RADAR
}

enum class TargetMode {
    OPTIMUM,
    RADIANT
}

private data class LiveMeteor(
    val angleRad: Float,
    val startOffsetDeg: Float,
    val lengthDeg: Float,
    val speedDegPerSec: Float,
    val birthSec: Float,
    val lifeSec: Float,
    val intensity: Float
)

@Composable
fun SkyTrackerCanvas(
    mode: ViewMode,
    targetMode: TargetMode,
    lat: Double,
    lon: Double,
    utcMillis: Long,
    phoneAzDeg: Double,
    phoneAltDeg: Double,
    radiant: HorizontalCoord,
    optimum: HorizontalCoord,
    showConstellations: Boolean,
    isLocked: Boolean,
    onManualPan: (deltaAz: Double, deltaAlt: Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalPalette.current
    var clockSec by remember { mutableFloatStateOf(0f) }
    var lastNanos by remember { mutableLongStateOf(0L) }

    // Continuous 60fps animation loop for meteor streaks and radar sweep
    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) lastNanos = nanos
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
                lastNanos = nanos
                clockSec += dt
            }
        }
    }

    // Deterministic pool of animated Geminid meteor streaks radiating outward from radiant
    val meteors = remember {
        val rng = Random(20261214)
        List(14) { idx ->
            LiveMeteor(
                angleRad = (rng.nextFloat() * 2f * PI.toFloat()),
                startOffsetDeg = 10f + rng.nextFloat() * 34f,
                lengthDeg = 12f + rng.nextFloat() * 18f,
                speedDegPerSec = 26f + rng.nextFloat() * 20f,
                birthSec = idx * 0.72f,
                lifeSec = 0.85f + rng.nextFloat() * 0.75f,
                intensity = 0.55f + rng.nextFloat() * 0.45f
            )
        }
    }

    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
    }

    val smallLabelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
    }

    val targetCoord = if (targetMode == TargetMode.OPTIMUM) optimum else radiant

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(mode) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val scale = 0.18
                    onManualPan(-dragAmount.x * scale, dragAmount.y * scale)
                }
            }
    ) {
        // Canvas text follows the type scale and the system font size
        labelPaint.textSize = 14.sp.toPx()
        smallLabelPaint.textSize = 12.sp.toPx()
        labelPaint.color = palette.textSecondary.toArgb()
        smallLabelPaint.color = palette.textSecondary.copy(alpha = 0.8f).toArgb()

        if (mode == ViewMode.RADAR) {
            drawRadarDome(
                paletteSurface = palette.surface,
                gridColor = palette.border,
                starColor = palette.starPrimary,
                starMuted = palette.starMuted,
                textPrimary = palette.textPrimary,
                textSecondary = palette.textSecondary,
                accent = palette.accent,
                labelPaint = labelPaint,
                smallLabelPaint = smallLabelPaint,
                lat = lat,
                lon = lon,
                utcMillis = utcMillis,
                phoneAzDeg = phoneAzDeg,
                phoneAltDeg = phoneAltDeg,
                radiant = radiant,
                optimum = optimum,
                targetCoord = targetCoord,
                showConstellations = showConstellations,
                meteors = meteors,
                clockSec = clockSec,
                isLocked = isLocked
            )
        } else {
            drawSkyView(
                gridColor = palette.border,
                starColor = palette.starPrimary,
                starMuted = palette.starMuted,
                textPrimary = palette.textPrimary,
                textSecondary = palette.textSecondary,
                accent = palette.accent,
                labelPaint = labelPaint,
                smallLabelPaint = smallLabelPaint,
                lat = lat,
                lon = lon,
                utcMillis = utcMillis,
                phoneAzDeg = phoneAzDeg,
                phoneAltDeg = phoneAltDeg,
                radiant = radiant,
                optimum = optimum,
                targetCoord = targetCoord,
                showConstellations = showConstellations,
                meteors = meteors,
                clockSec = clockSec,
                isLocked = isLocked
            )
        }
    }
}

private fun DrawScope.drawRadarDome(
    paletteSurface: Color,
    gridColor: Color,
    starColor: Color,
    starMuted: Color,
    textPrimary: Color,
    textSecondary: Color,
    accent: Color,
    labelPaint: Paint,
    smallLabelPaint: Paint,
    lat: Double,
    lon: Double,
    utcMillis: Long,
    phoneAzDeg: Double,
    phoneAltDeg: Double,
    radiant: HorizontalCoord,
    optimum: HorizontalCoord,
    targetCoord: HorizontalCoord,
    showConstellations: Boolean,
    meteors: List<LiveMeteor>,
    clockSec: Float,
    isLocked: Boolean
) {
    val cx = size.width / 2f
    val cy = size.height * 0.46f
    val radius = min(size.width, size.height) * 0.41f

    fun projectPolar(h: HorizontalCoord): Offset? {
        if (h.altitudeDeg < -4.0) return null
        val r = radius * ((90.0 - h.altitudeDeg.coerceIn(0.0, 90.0)) / 90.0).toFloat()
        val theta = SkyMath.degToRad(h.azimuthDeg - 90.0)
        return Offset(
            x = cx + (r * cos(theta)).toFloat(),
            y = cy + (r * sin(theta)).toFloat()
        )
    }

    // Concentric altitude rings (0°, 30°, 60°)
    listOf(1.0f, 2f / 3f, 1f / 3f).forEachIndexed { idx, frac ->
        drawCircle(
            color = if (idx == 0) gridColor else gridColor.copy(alpha = 0.55f),
            radius = radius * frac,
            center = Offset(cx, cy),
            style = Stroke(width = if (idx == 0) 1.5.dp.toPx() else 1.dp.toPx())
        )
    }

    // Cardinal spokes
    for (deg in listOf(0, 45, 90, 135)) {
        val rad = SkyMath.degToRad(deg.toDouble())
        val dx = (radius * cos(rad)).toFloat()
        val dy = (radius * sin(rad)).toFloat()
        drawLine(
            color = gridColor.copy(alpha = 0.4f),
            start = Offset(cx - dx, cy - dy),
            end = Offset(cx + dx, cy + dy),
            strokeWidth = 1.dp.toPx()
        )
    }

    // Subtle radar sweep line
    val sweepAngle = SkyMath.degToRad((clockSec * 28.0) % 360.0 - 90.0)
    val sweepEnd = Offset(
        cx + (radius * cos(sweepAngle)).toFloat(),
        cy + (radius * sin(sweepAngle)).toFloat()
    )
    drawLine(
        color = accent.copy(alpha = 0.25f),
        start = Offset(cx, cy),
        end = sweepEnd,
        strokeWidth = 1.5.dp.toPx(),
        cap = StrokeCap.Round
    )

    // Altitude ring micro labels
    smallLabelPaint.color = textSecondary.copy(alpha = 0.65f).toArgb()
    drawContext.canvas.nativeCanvas.drawText("60°", cx + 18f, cy - radius * (1f / 3f) + 22f, smallLabelPaint)
    drawContext.canvas.nativeCanvas.drawText("30°", cx + 18f, cy - radius * (2f / 3f) + 22f, smallLabelPaint)

    // Cardinal labels outside horizon ring
    labelPaint.color = textSecondary.toArgb()
    val cardOffset = radius + 24.dp.toPx()
    drawContext.canvas.nativeCanvas.drawText("N", cx, cy - cardOffset + 10f, labelPaint)
    drawContext.canvas.nativeCanvas.drawText("S", cx, cy + cardOffset + 10f, labelPaint)
    drawContext.canvas.nativeCanvas.drawText("E", cx + cardOffset, cy + 10f, labelPaint)
    drawContext.canvas.nativeCanvas.drawText("W", cx - cardOffset, cy + 10f, labelPaint)

    // Ambient stars
    SkyMath.ambientStars.forEach { (ra, dec) ->
        val h = SkyMath.equatorialToHorizontal(ra, dec, lat, lon, utcMillis)
        val p = projectPolar(h) ?: return@forEach
        drawCircle(color = starMuted.copy(alpha = 0.45f), radius = 1.4.dp.toPx(), center = p)
    }

    // Constellations
    if (showConstellations) {
        SkyMath.constellations.forEach { constellation ->
            val pts = constellation.stars.map {
                projectPolar(SkyMath.equatorialToHorizontal(it.raDeg, it.decDeg, lat, lon, utcMillis))
            }
            constellation.edges.forEach { (a, b) ->
                val p1 = pts[a]
                val p2 = pts[b]
                if (p1 != null && p2 != null) {
                    drawLine(
                        color = starColor.copy(alpha = if (constellation.name == "Gemini") 0.55f else 0.25f),
                        start = p1,
                        end = p2,
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }
            pts.forEachIndexed { idx, p ->
                if (p != null) {
                    val mag = constellation.stars[idx].mag
                    val r = (3.4 - mag * 0.45).coerceIn(1.4, 3.6).dp.toPx()
                    drawCircle(
                        color = if (constellation.name == "Gemini") starColor else starColor.copy(alpha = 0.8f),
                        radius = r,
                        center = p
                    )
                }
            }
            val labelAnchor = pts.firstOrNull { it != null }
            if (labelAnchor != null) {
                smallLabelPaint.color = if (constellation.name == "Gemini") {
                    textPrimary.copy(alpha = 0.9f).toArgb()
                } else {
                    textSecondary.copy(alpha = 0.65f).toArgb()
                }
                drawContext.canvas.nativeCanvas.drawText(
                    constellation.name.uppercase(),
                    labelAnchor.x,
                    labelAnchor.y - 14f,
                    smallLabelPaint
                )
            }
        }
    }

    // Phone look-direction cone
    val phoneRad = SkyMath.degToRad(phoneAzDeg - 90.0)
    val halfCone = SkyMath.degToRad(22.0)
    val conePath = Path().apply {
        moveTo(cx, cy)
        lineTo(
            cx + (radius * cos(phoneRad - halfCone)).toFloat(),
            cy + (radius * sin(phoneRad - halfCone)).toFloat()
        )
        lineTo(
            cx + (radius * cos(phoneRad + halfCone)).toFloat(),
            cy + (radius * sin(phoneRad + halfCone)).toFloat()
        )
        close()
    }
    drawPath(conePath, color = textPrimary.copy(alpha = 0.06f))

    // Animated Geminid meteor streaks radiating outward from radiant
    val radPt = projectPolar(radiant)
    val streakOriginAz = radiant.azimuthDeg
    val streakOriginAlt = radiant.altitudeDeg.coerceAtLeast(10.0)
    val periodSec = 10.0f
    meteors.forEach { m ->
        val t = (clockSec - m.birthSec).mod(periodSec)
        if (t in 0f..m.lifeSec) {
            val progress = t / m.lifeSec
            val fade = sin(progress * PI.toFloat()).coerceIn(0f, 1f)
            val dist = m.startOffsetDeg + progress * m.speedDegPerSec
            val tailDist = (dist - m.lengthDeg).coerceAtLeast(2f)

            val headCoord = HorizontalCoord(
                azimuthDeg = SkyMath.normalize360(streakOriginAz + cos(m.angleRad) * dist),
                altitudeDeg = (streakOriginAlt + sin(m.angleRad) * dist * 0.65).coerceIn(2.0, 88.0)
            )
            val tailCoord = HorizontalCoord(
                azimuthDeg = SkyMath.normalize360(streakOriginAz + cos(m.angleRad) * tailDist),
                altitudeDeg = (streakOriginAlt + sin(m.angleRad) * tailDist * 0.65).coerceIn(2.0, 88.0)
            )
            val pHead = projectPolar(headCoord)
            val pTail = projectPolar(tailCoord)
            if (pHead != null && pTail != null) {
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, accent.copy(alpha = fade * m.intensity)),
                        start = pTail,
                        end = pHead
                    ),
                    start = pTail,
                    end = pHead,
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = textPrimary.copy(alpha = fade * m.intensity),
                    radius = 2.dp.toPx(),
                    center = pHead
                )
            }
        }
    }

    // Optimum viewing target marker
    val optPt = projectPolar(optimum)
    if (optPt != null) {
        drawCircle(
            color = accent,
            radius = 12.dp.toPx(),
            center = optPt,
            style = Stroke(width = 1.5.dp.toPx())
        )
        drawCircle(
            color = accent,
            radius = 3.dp.toPx(),
            center = optPt
        )
        if (radPt != null) {
            drawLine(
                color = accent.copy(alpha = 0.45f),
                start = radPt,
                end = optPt,
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
            )
        }
        smallLabelPaint.color = accent.toArgb()
        drawContext.canvas.nativeCanvas.drawText("BEST", optPt.x, optPt.y + 34.dp.toPx(), smallLabelPaint)
    }

    // Radiant core marker
    if (radPt != null) {
        val pulse = 1f + 0.25f * sin(clockSec * 3.2f)
        drawCircle(
            color = textPrimary.copy(alpha = 0.35f),
            radius = 9.dp.toPx() * pulse,
            center = radPt,
            style = Stroke(width = 1.2.dp.toPx())
        )
        drawCircle(
            color = textPrimary,
            radius = 3.dp.toPx(),
            center = radPt
        )
        smallLabelPaint.color = textPrimary.toArgb()
        drawContext.canvas.nativeCanvas.drawText("RAD", radPt.x, radPt.y - 18f, smallLabelPaint)
    }

    // User pointing dot
    val userPt = projectPolar(HorizontalCoord(phoneAzDeg, phoneAltDeg.coerceAtLeast(0.0)))
    if (userPt != null) {
        drawCircle(
            color = if (isLocked) accent else textPrimary,
            radius = 5.dp.toPx(),
            center = userPt,
            style = Stroke(width = 2.dp.toPx())
        )
    }
}

private fun DrawScope.drawSkyView(
    gridColor: Color,
    starColor: Color,
    starMuted: Color,
    textPrimary: Color,
    textSecondary: Color,
    accent: Color,
    labelPaint: Paint,
    smallLabelPaint: Paint,
    lat: Double,
    lon: Double,
    utcMillis: Long,
    phoneAzDeg: Double,
    phoneAltDeg: Double,
    radiant: HorizontalCoord,
    optimum: HorizontalCoord,
    targetCoord: HorizontalCoord,
    showConstellations: Boolean,
    meteors: List<LiveMeteor>,
    clockSec: Float,
    isLocked: Boolean
) {
    val cx = size.width / 2f
    val cy = size.height * 0.46f
    val fovHorizontal = 92.0
    val pxPerDeg = (size.width / fovHorizontal).toFloat()

    fun projectSky(h: HorizontalCoord): Offset {
        val dAz = SkyMath.shortestAngleDiff(h.azimuthDeg, phoneAzDeg)
        val dAlt = h.altitudeDeg - phoneAltDeg
        return Offset(
            x = cx + (dAz * pxPerDeg).toFloat(),
            y = cy - (dAlt * pxPerDeg).toFloat()
        )
    }

    // Subtle elevation grid lines (horizon 0°, 30°, 60°, 90°)
    for (alt in listOf(0, 30, 60, 90)) {
        val y = cy - ((alt - phoneAltDeg) * pxPerDeg).toFloat()
        if (y in -40f..(size.height + 40f)) {
            drawLine(
                color = if (alt == 0) textSecondary.copy(alpha = 0.45f) else gridColor.copy(alpha = 0.45f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = if (alt == 0) 1.5.dp.toPx() else 1.dp.toPx(),
                pathEffect = if (alt == 0) null else PathEffect.dashPathEffect(floatArrayOf(12f, 12f), 0f)
            )
            smallLabelPaint.color = textSecondary.copy(alpha = 0.65f).toArgb()
            drawContext.canvas.nativeCanvas.drawText(
                if (alt == 0) "HORIZON" else "$alt°",
                52f,
                y - 10f,
                smallLabelPaint
            )
        }
    }

    // Cardinal horizon compass ticks
    val horizonY = cy - ((0.0 - phoneAltDeg) * pxPerDeg).toFloat()
    listOf(0.0 to "N", 45.0 to "NE", 90.0 to "E", 135.0 to "SE", 180.0 to "S", 225.0 to "SW", 270.0 to "W", 315.0 to "NW")
        .forEach { (az, label) ->
            val dAz = SkyMath.shortestAngleDiff(az, phoneAzDeg)
            if (abs(dAz) <= 58.0) {
                val x = cx + (dAz * pxPerDeg).toFloat()
                drawLine(
                    color = gridColor.copy(alpha = 0.3f),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1.dp.toPx()
                )
                labelPaint.color = textSecondary.toArgb()
                drawContext.canvas.nativeCanvas.drawText(
                    label,
                    x,
                    horizonY.coerceIn(110f, size.height - 160f) + 36f,
                    labelPaint
                )
            }
        }

    // Ambient stars
    SkyMath.ambientStars.forEach { (ra, dec) ->
        val h = SkyMath.equatorialToHorizontal(ra, dec, lat, lon, utcMillis)
        if (h.altitudeDeg < -2.0) return@forEach
        val p = projectSky(h)
        if (p.x in -10f..(size.width + 10f) && p.y in -10f..(size.height + 10f)) {
            drawCircle(color = starMuted.copy(alpha = 0.5f), radius = 1.5.dp.toPx(), center = p)
        }
    }

    // Constellations
    if (showConstellations) {
        SkyMath.constellations.forEach { c ->
            val pts = c.stars.map {
                val h = SkyMath.equatorialToHorizontal(it.raDeg, it.decDeg, lat, lon, utcMillis)
                if (h.altitudeDeg > -10.0) projectSky(h) else null
            }
            c.edges.forEach { (a, b) ->
                val p1 = pts[a]
                val p2 = pts[b]
                if (p1 != null && p2 != null) {
                    drawLine(
                        color = starColor.copy(alpha = if (c.name == "Gemini") 0.65f else 0.30f),
                        start = p1,
                        end = p2,
                        strokeWidth = if (c.name == "Gemini") 1.5.dp.toPx() else 1.dp.toPx()
                    )
                }
            }
            pts.forEachIndexed { idx, p ->
                if (p != null && p.x in -30f..(size.width + 30f) && p.y in -30f..(size.height + 30f)) {
                    val star = c.stars[idx]
                    val r = (4.0 - star.mag * 0.5).coerceIn(1.6, 4.2).dp.toPx()
                    drawCircle(
                        color = if (c.name == "Gemini") starColor else starColor.copy(alpha = 0.85f),
                        radius = r,
                        center = p
                    )
                    if (star.mag < 1.8) {
                        smallLabelPaint.color = textSecondary.copy(alpha = 0.78f).toArgb()
                        drawContext.canvas.nativeCanvas.drawText(star.name, p.x, p.y + 24f, smallLabelPaint)
                    }
                }
            }
            val anchor = pts.firstOrNull { it != null && it.x in 40f..(size.width - 40f) && it.y in 80f..(size.height - 160f) }
            if (anchor != null) {
                labelPaint.color = if (c.name == "Gemini") textPrimary.toArgb() else textSecondary.copy(alpha = 0.75f).toArgb()
                drawContext.canvas.nativeCanvas.drawText(c.name.uppercase(), anchor.x, anchor.y - 24f, labelPaint)
            }
        }
    }

    // Animated Geminid meteor streaks radiating outward from radiant
    val periodSec = 10.0f
    meteors.forEach { m ->
        val t = (clockSec - m.birthSec).mod(periodSec)
        if (t in 0f..m.lifeSec) {
            val progress = t / m.lifeSec
            val fade = sin(progress * PI.toFloat()).coerceIn(0f, 1f)
            val dist = m.startOffsetDeg + progress * m.speedDegPerSec
            val tailDist = (dist - m.lengthDeg).coerceAtLeast(2f)

            val headCoord = HorizontalCoord(
                azimuthDeg = SkyMath.normalize360(radiant.azimuthDeg + cos(m.angleRad) * dist),
                altitudeDeg = radiant.altitudeDeg + sin(m.angleRad) * dist * 0.75
            )
            val tailCoord = HorizontalCoord(
                azimuthDeg = SkyMath.normalize360(radiant.azimuthDeg + cos(m.angleRad) * tailDist),
                altitudeDeg = radiant.altitudeDeg + sin(m.angleRad) * tailDist * 0.75
            )
            val pHead = projectSky(headCoord)
            val pTail = projectSky(tailCoord)
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, accent.copy(alpha = fade * m.intensity)),
                    start = pTail,
                    end = pHead
                ),
                start = pTail,
                end = pHead,
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = textPrimary.copy(alpha = fade * m.intensity),
                radius = 2.2.dp.toPx(),
                center = pHead
            )
        }
    }

    // Radiant marker
    val radPt = projectSky(radiant)
    val radInBounds = radPt.x in 24f..(size.width - 24f) && radPt.y in 80f..(size.height - 140f)
    if (radInBounds) {
        val pulse = 1f + 0.25f * sin(clockSec * 3.0f)
        drawCircle(
            color = textPrimary.copy(alpha = 0.35f),
            radius = 16.dp.toPx() * pulse,
            center = radPt,
            style = Stroke(width = 1.dp.toPx())
        )
        drawCircle(
            color = textPrimary,
            radius = 3.5.dp.toPx(),
            center = radPt
        )
        smallLabelPaint.color = textPrimary.toArgb()
        drawContext.canvas.nativeCanvas.drawText("RADIANT", radPt.x, radPt.y - 24.dp.toPx(), smallLabelPaint)
    }

    // Optimum target marker
    val optPt = projectSky(optimum)
    val optInBounds = optPt.x in 24f..(size.width - 24f) && optPt.y in 80f..(size.height - 140f)
    if (optInBounds) {
        drawCircle(
            color = accent,
            radius = 22.dp.toPx(),
            center = optPt,
            style = Stroke(width = 1.5.dp.toPx())
        )
        drawLine(
            color = accent,
            start = Offset(optPt.x - 30.dp.toPx(), optPt.y),
            end = Offset(optPt.x - 16.dp.toPx(), optPt.y),
            strokeWidth = 1.5.dp.toPx()
        )
        drawLine(
            color = accent,
            start = Offset(optPt.x + 16.dp.toPx(), optPt.y),
            end = Offset(optPt.x + 30.dp.toPx(), optPt.y),
            strokeWidth = 1.5.dp.toPx()
        )
        smallLabelPaint.color = accent.toArgb()
        drawContext.canvas.nativeCanvas.drawText("OPTIMUM VIEW", optPt.x, optPt.y + 38.dp.toPx(), smallLabelPaint)
    }

    // Guide vector & edge chevron toward active target if off-center
    val tgtPt = projectSky(targetCoord)
    val dx = tgtPt.x - cx
    val dy = tgtPt.y - cy
    val distPx = sqrt(dx * dx + dy * dy)
    if (distPx > 46.dp.toPx()) {
        val ux = dx / distPx
        val uy = dy / distPx
        val arrowR = min(distPx - 28.dp.toPx(), 110.dp.toPx())
        val tip = Offset(cx + ux * arrowR, cy + uy * arrowR)
        val base = Offset(cx + ux * 40.dp.toPx(), cy + uy * 40.dp.toPx())

        drawLine(
            color = accent.copy(alpha = 0.7f),
            start = base,
            end = tip,
            strokeWidth = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
            cap = StrokeCap.Round
        )

        val perpX = -uy
        val perpY = ux
        val wing = 8.dp.toPx()
        drawLine(
            color = accent,
            start = tip,
            end = Offset(tip.x - ux * wing + perpX * wing * 0.7f, tip.y - uy * wing + perpY * wing * 0.7f),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = accent,
            start = tip,
            end = Offset(tip.x - ux * wing - perpX * wing * 0.7f, tip.y - uy * wing - perpY * wing * 0.7f),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // Center crosshair (phone optical axis)
    val reticleColor = if (isLocked) accent else textPrimary.copy(alpha = 0.85f)
    val rInner = 14.dp.toPx()
    val rOuter = 26.dp.toPx()
    drawCircle(
        color = reticleColor,
        radius = rInner,
        center = Offset(cx, cy),
        style = Stroke(width = 1.5.dp.toPx())
    )
    drawLine(reticleColor, Offset(cx - rOuter, cy), Offset(cx - rInner - 3.dp.toPx(), cy), 1.5.dp.toPx(), StrokeCap.Round)
    drawLine(reticleColor, Offset(cx + rInner + 3.dp.toPx(), cy), Offset(cx + rOuter, cy), 1.5.dp.toPx(), StrokeCap.Round)
    drawLine(reticleColor, Offset(cx, cy - rOuter), Offset(cx, cy - rInner - 3.dp.toPx()), 1.5.dp.toPx(), StrokeCap.Round)
    drawLine(reticleColor, Offset(cx, cy + rInner + 3.dp.toPx()), Offset(cx, cy + rOuter), 1.5.dp.toPx(), StrokeCap.Round)
}
