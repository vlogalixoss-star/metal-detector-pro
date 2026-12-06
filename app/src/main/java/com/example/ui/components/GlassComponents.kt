package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ads.AdMobConfig
import com.example.core.detection.AlertTier
import com.example.core.detection.ProcessedSignal
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassCardBase
import com.example.ui.theme.GlassCardElevated
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.PurpleGlow
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun FuturisticBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        DeepBlack,
                        Color(0xFF081022),
                        Color(0xFF060B18),
                        DeepBlack
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(NeonBlue.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.18f, size.height * 0.12f),
                    radius = size.width * 0.65f
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.18f, size.height * 0.12f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(PurpleGlow.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.55f),
                    radius = size.width * 0.55f
                ),
                radius = size.width * 0.55f,
                center = Offset(size.width * 0.85f, size.height * 0.55f)
            )
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    accentColor: Color = GlassBorder,
    elevated: Boolean = false,
    content: @Composable () -> Unit
) {
    val bgBrush = Brush.linearGradient(
        colors = if (elevated) {
            listOf(GlassCardElevated.copy(alpha = 0.88f), GlassCardBase.copy(alpha = 0.72f))
        } else {
            listOf(GlassCardBase.copy(alpha = 0.82f), Color(0xFF090F1E).copy(alpha = 0.78f))
        }
    )
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, accentColor)
    ) {
        CompositionLocalProvider(LocalContentColor provides TextPrimary) {
            Box(
                modifier = Modifier
                    .background(bgBrush)
                    .padding(16.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
fun CircularMagneticGauge(
    currentValue: Float,
    peakValue: Float,
    unitLabel: String,
    peakLabel: String,
    statusLabel: String,
    normalizedIntensity: Float,
    alertTier: AlertTier,
    isDetecting: Boolean,
    modifier: Modifier = Modifier,
    gaugeSize: Dp = 256.dp
) {
    val animatedIntensity by animateFloatAsState(
        targetValue = if (isDetecting) normalizedIntensity.coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "gauge_intensity"
    )

    val activeColor = when (alertTier) {
        AlertTier.HIGH -> AlertCrimson
        AlertTier.MEDIUM -> GoldAccent
        AlertTier.LOW -> ElectricCyan
        AlertTier.NONE -> if (isDetecting) ElectricCyan else NeonBlue
    }

    Box(
        modifier = modifier.size(gaugeSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension / 2f

            // Data-driven concentric electromagnetic waves (scale strictly with real intensity)
            if (isDetecting && animatedIntensity > 0.05f) {
                for (waveIdx in 1..3) {
                    val waveRadius = maxR * (0.76f + (waveIdx * 0.07f * animatedIntensity))
                    val waveAlpha = ((0.35f - waveIdx * 0.08f) * animatedIntensity).coerceIn(0f, 0.4f)
                    drawCircle(
                        color = activeColor.copy(alpha = waveAlpha),
                        radius = waveRadius,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }

            // Outer brushed metallic bezel
            val ringRadius = maxR * 0.80f
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color(0xFF394666),
                        Color(0xFF151D30),
                        Color(0xFF4A5B80),
                        Color(0xFF151D30),
                        Color(0xFF394666)
                    ),
                    center = center
                ),
                radius = ringRadius,
                center = center,
                style = Stroke(width = 12.dp.toPx())
            )

            // Inner dark dial face
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activeColor.copy(alpha = if (isDetecting) 0.14f + 0.12f * animatedIntensity else 0.05f),
                        Color(0xFF070C17)
                    ),
                    center = center,
                    radius = ringRadius
                ),
                radius = ringRadius - 6.dp.toPx(),
                center = center
            )

            // Segmented ticks along 270° sweep (135° start to +270° sweep)
            val totalTicks = 54
            val activeTicks = (totalTicks * animatedIntensity).toInt()
            val tickOuterR = ringRadius - 12.dp.toPx()
            val tickInnerR = ringRadius - 24.dp.toPx()

            for (i in 0..totalTicks) {
                val angleDeg = 135.0 + (270.0 * i / totalTicks)
                val angleRad = Math.toRadians(angleDeg)
                val start = Offset(
                    x = center.x + (tickInnerR * cos(angleRad)).toFloat(),
                    y = center.y + (tickInnerR * sin(angleRad)).toFloat()
                )
                val end = Offset(
                    x = center.x + (tickOuterR * cos(angleRad)).toFloat(),
                    y = center.y + (tickOuterR * sin(angleRad)).toFloat()
                )
                val isLit = i <= activeTicks && isDetecting
                val tickColor = when {
                    !isLit -> Color(0xFF253252)
                    i > totalTicks * 0.72 -> AlertCrimson
                    i > totalTicks * 0.42 -> GoldAccent
                    else -> ElectricCyan
                }
                drawLine(
                    color = tickColor,
                    start = start,
                    end = end,
                    strokeWidth = if (i % 9 == 0) 3.dp.toPx() else 1.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Glowing sweep progress arc
            if (isDetecting && animatedIntensity > 0.01f) {
                val arcRadius = ringRadius - 30.dp.toPx()
                drawArc(
                    color = activeColor.copy(alpha = 0.85f),
                    startAngle = 135f,
                    sweepAngle = 270f * animatedIntensity,
                    useCenter = false,
                    topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                    size = Size(arcRadius * 2f, arcRadius * 2f),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Compass / indicator dot along arc tip
            val needleAngle = Math.toRadians(135.0 + 270.0 * animatedIntensity)
            val dotR = ringRadius - 30.dp.toPx()
            val dotPos = Offset(
                x = center.x + (dotR * cos(needleAngle)).toFloat(),
                y = center.y + (dotR * sin(needleAngle)).toFloat()
            )
            if (isDetecting) {
                drawCircle(color = Color.White, radius = 4.5.dp.toPx(), center = dotPos)
                drawCircle(color = activeColor.copy(alpha = 0.5f), radius = 8.dp.toPx(), center = dotPos)
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelSmall,
                color = activeColor
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = String.format("%.1f", currentValue),
                    style = MaterialTheme.typography.displayLarge,
                    color = TextPrimary
                )
                Text(
                    text = " $unitLabel",
                    style = MaterialTheme.typography.titleMedium,
                    color = activeColor,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(activeColor.copy(alpha = 0.16f))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "$peakLabel ${String.format("%.1f", peakValue)} $unitLabel",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = activeColor
                )
            }
        }
    }
}

@Composable
fun LiveWaveformChart(
    history: List<ProcessedSignal>,
    title: String,
    showAxes: Boolean,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )
                if (showAxes) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("X", style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                        Text("Y", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        Text("Z", style = MaterialTheme.typography.labelSmall, color = AlertCrimson)
                    }
                } else {
                    Text(
                        text = "LIVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldSignal
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                val w = size.width
                val h = size.height
                val gridLines = 4
                for (i in 0..gridLines) {
                    val y = h * i / gridLines
                    drawLine(
                        color = Color(0xFF1F2B47),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                if (history.size < 2) return@Canvas

                if (showAxes && history.all { it.rawSignal.axisX != null }) {
                    val xs = history.map { it.rawSignal.axisX ?: 0f }
                    val ys = history.map { it.rawSignal.axisY ?: 0f }
                    val zs = history.map { it.rawSignal.axisZ ?: 0f }
                    val allVals = xs + ys + zs
                    val minV = (allVals.minOrNull() ?: -50f) - 5f
                    val maxV = (allVals.maxOrNull() ?: 50f) + 5f
                    val range = (maxV - minV).coerceAtLeast(10f)

                    drawSeries(xs, minV, range, w, h, GoldAccent)
                    drawSeries(ys, minV, range, w, h, ElectricCyan)
                    drawSeries(zs, minV, range, w, h, AlertCrimson)
                } else {
                    val values = history.map { it.smoothedValue }
                    val minV = (values.minOrNull() ?: 0f) - 2f
                    val maxV = (values.maxOrNull() ?: 100f) + 2f
                    val range = (maxV - minV).coerceAtLeast(10f)
                    drawSeries(values, minV, range, w, h, ElectricCyan)
                }
            }
            if (history.isEmpty()) {
                Text(
                    text = "Awaiting real-time signal stream…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSeries(
    values: List<Float>,
    minV: Float,
    range: Float,
    w: Float,
    h: Float,
    color: Color
) {
    if (values.size < 2) return
    val path = Path()
    val stepX = w / (values.size - 1).coerceAtLeast(1)
    values.forEachIndexed { idx, v ->
        val x = idx * stepX
        val norm = ((v - minV) / range).coerceIn(0f, 1f)
        val y = h - (norm * h)
        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
    )
}

@Composable
fun BannerAdContainer(
    canRequestAds: Boolean,
    modifier: Modifier = Modifier
) {
    if (!canRequestAds) return
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { ctx ->
                try {
                    AdView(ctx).apply {
                        setAdSize(AdSize.BANNER)
                        adUnitId = AdMobConfig.bannerAdUnitId
                        loadAd(AdRequest.Builder().build())
                    }
                } catch (_: Throwable) {
                    android.view.View(ctx)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
