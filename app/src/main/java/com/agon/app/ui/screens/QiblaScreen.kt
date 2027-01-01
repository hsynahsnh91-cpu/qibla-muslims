package com.agon.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.agon.app.R
import com.agon.app.data.CompassReading
import com.agon.app.data.Settings
import com.agon.app.data.compassFlow
import com.agon.app.data.hasCompass
import com.agon.app.domain.PrayerCalculator
import com.agon.app.domain.Qibla
import com.agon.app.ui.components.AppCard
import com.agon.app.ui.components.LocalFmt
import com.agon.app.ui.components.LocalMotion
import com.agon.app.ui.components.SectionTitle
import com.agon.app.ui.components.khatam
import com.agon.app.ui.components.motionSpec
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaScreen(settings: Settings, padding: PaddingValues) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val fmt = LocalFmt.current
    val now by rememberNow()
    val bearing = Qibla.bearing(settings.latitude, settings.longitude)
    val available = remember { hasCompass(context) }
    var reading by remember { mutableStateOf<CompassReading?>(null) }
    LaunchedEffect(settings.latitude, settings.longitude, available) {
        if (available) owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            compassFlow(context, settings.latitude, settings.longitude).collect { reading = it }
        }
    }

    // Unwrapped rotation so the dial never spins the long way round at 359° -> 0°.
    var rotation by remember { mutableFloatStateOf(0f) }
    val heading = reading?.heading ?: 0f
    LaunchedEffect(heading) { rotation += Qibla.delta(rotation.toDouble(), heading.toDouble()).toFloat() }
    val animated by animateFloatAsState(rotation, motionSpec(LocalMotion.current, bouncy = false), label = "dial")

    val turn = Qibla.delta(heading.toDouble(), bearing)
    val aligned = reading != null && reading?.tilted == false && abs(turn) <= 4
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(aligned) { if (aligned) haptic.performHapticFeedback(HapticFeedbackType.LongPress) }

    val (altitude, sunAzimuth) = PrayerCalculator.sunHorizontal(now, settings.latitude, settings.longitude)

    ScreenColumn(padding) {
        item {
            Text(stringResource(R.string.qibla_title), style = MaterialTheme.typography.headlineMedium)
            Text(
                stringResource(R.string.qibla_bearing, fmt.number(bearing.roundToInt())) + "  ·  " +
                    stringResource(R.string.distance_km, fmt.number(Qibla.distanceKm(settings.latitude, settings.longitude).roundToInt())),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            val status = when {
                !available -> stringResource(R.string.no_compass)
                reading == null -> stringResource(R.string.compass_waiting)
                reading?.tilted == true -> stringResource(R.string.hold_flat)
                aligned -> stringResource(R.string.facing_qibla)
                turn > 0 -> stringResource(R.string.turn_right, fmt.number(abs(turn).roundToInt()))
                else -> stringResource(R.string.turn_left, fmt.number(abs(turn).roundToInt()))
            }
            val statusColor by animateColorAsState(
                if (aligned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface, label = "status",
            )
            Text(
                status,
                Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                textAlign = TextAlign.Center, color = statusColor,
                style = if (available) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.bodyLarge,
            )
        }
        item {
            Dial(
                heading = animated,
                bearing = bearing.toFloat(),
                sunAzimuth = if (altitude > 0) sunAzimuth.toFloat() else null,
                aligned = aligned,
                modifier = Modifier.fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally)
                    .widthIn(max = 420.dp).fillMaxWidth().aspectRatio(1f),
            )
        }
        if (reading?.lowAccuracy == true) item { Warning(stringResource(R.string.calibrate)) }
        if (reading?.interference == true) item { Warning(stringResource(R.string.interference)) }
        item {
            AppCard {
                SectionTitle(stringResource(R.string.sun_title))
                if (altitude > 0) {
                    val d = Qibla.delta(sunAzimuth, bearing)
                    Text(
                        stringResource(if (d >= 0) R.string.sun_right else R.string.sun_left, fmt.number(abs(d).roundToInt())),
                        Modifier.padding(top = 6.dp),
                    )
                    Text(stringResource(R.string.sun_warning), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                } else {
                    Text(stringResource(R.string.sun_down), Modifier.padding(top = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun Warning(text: String) {
    AppCard { Text(text, color = MaterialTheme.colorScheme.error) }
}

@Composable
private fun Dial(heading: Float, bearing: Float, sunAzimuth: Float?, aligned: Boolean, modifier: Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val face = MaterialTheme.colorScheme.surfaceContainer
    val faint = MaterialTheme.colorScheme.outlineVariant
    val gold = Color(0xFFD9AE55)
    val labels = listOf(R.string.north, R.string.east, R.string.south, R.string.west).map { stringResource(it) }
    val description = stringResource(R.string.qibla_title)
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.titleMedium.copy(color = onSurface)

    Canvas(modifier.semantics { contentDescription = description }) {
        val r = size.minDimension / 2 - 4.dp.toPx()
        fun polar(degrees: Float, radius: Float): Offset {
            val a = Math.toRadians(degrees - 90.0)
            return Offset(center.x + radius * cos(a).toFloat(), center.y + radius * sin(a).toFloat())
        }
        drawCircle(face, r)
        drawCircle(if (aligned) primary else faint, r, style = Stroke(if (aligned) 5.dp.toPx() else 1.5.dp.toPx()))
        rotate(-heading) {
            for (d in 0 until 360 step 5) {
                val major = d % 30 == 0
                drawLine(
                    if (major) onSurface else faint,
                    polar(d.toFloat(), r * 0.95f), polar(d.toFloat(), r * if (major) 0.87f else 0.91f),
                    if (major) 2.dp.toPx() else 1.dp.toPx(),
                )
            }
            khatam(center, r * 0.55f, faint, strokeWidth = 1.5.dp.toPx())
            khatam(center, r * 0.42f, faint, rotation = 22.5f, strokeWidth = 1.dp.toPx())
            // Qibla needle
            val needle = Path().apply {
                val tip = polar(bearing, r * 0.66f)
                val left = polar(bearing - 90, r * 0.06f)
                val right = polar(bearing + 90, r * 0.06f)
                moveTo(tip.x, tip.y); lineTo(left.x, left.y); lineTo(right.x, right.y); close()
            }
            drawPath(needle, primary)
            drawLine(primary.copy(alpha = 0.35f), center, polar(bearing + 180, r * 0.35f), 4.dp.toPx(), StrokeCap.Round)
            // Kaaba marker
            val k = polar(bearing, r * 0.77f)
            val s = r * 0.14f
            rotate(bearing, k) {
                drawRect(Color(0xFF111111), k - Offset(s / 2, s / 2), Size(s, s))
                drawRect(gold, k - Offset(s / 2, s * 0.27f), Size(s, s * 0.13f))
                drawRect(gold, k - Offset(s / 2, s / 2), Size(s, s), style = Stroke(1.dp.toPx()))
            }
            sunAzimuth?.let {
                val p = polar(it, r * 0.77f)
                drawCircle(Color(0x55FFB300), 12.dp.toPx(), p)
                drawCircle(Color(0xFFFFB300), 7.dp.toPx(), p)
            }
        }
        labels.forEachIndexed { i, label ->
            val layout = measurer.measure(label, labelStyle)
            val p = polar(i * 90f - heading, r * 0.62f)
            drawText(layout, topLeft = p - Offset(layout.size.width / 2f, layout.size.height / 2f))
        }
        drawCircle(primary, 7.dp.toPx(), center)
        // Fixed pointer: the direction the top of the phone is facing.
        val top = Path().apply {
            moveTo(center.x, center.y - r + 16.dp.toPx())
            lineTo(center.x - 10.dp.toPx(), center.y - r - 4.dp.toPx())
            lineTo(center.x + 10.dp.toPx(), center.y - r - 4.dp.toPx())
            close()
        }
        drawPath(top, if (aligned) primary else onSurface)
    }
}
