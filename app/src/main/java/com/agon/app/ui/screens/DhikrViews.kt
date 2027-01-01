package com.agon.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.agon.app.R
import com.agon.app.data.Dhikr
import com.agon.app.data.DhikrCategory
import com.agon.app.ui.components.LocalFmt
import com.agon.app.ui.components.LocalMotion
import com.agon.app.ui.components.motionSpec
import com.agon.app.ui.components.springClick
import com.agon.app.ui.theme.Amiri

fun categoryRes(c: DhikrCategory) = when (c) {
    DhikrCategory.MORNING -> R.string.morning
    DhikrCategory.EVENING -> R.string.evening
    DhikrCategory.AFTER_PRAYER -> R.string.after_prayer
    DhikrCategory.SLEEP -> R.string.sleep
    DhikrCategory.WAKING -> R.string.waking
}

@Composable
fun DhikrText(dhikr: Dhikr, modifier: Modifier = Modifier) {
    val arabic = LocalConfiguration.current.locales[0].language == "ar"
    val base = MaterialTheme.typography.headlineSmall
    Column(modifier.fillMaxWidth()) {
        Text(
            dhikr.text,
            Modifier.fillMaxWidth(),
            style = TextStyle(
                fontFamily = Amiri, fontSize = base.fontSize, lineHeight = base.fontSize * 1.95,
                textDirection = TextDirection.Rtl, textAlign = TextAlign.Center,
            ),
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (!arabic) Text(
            dhikr.meaning, Modifier.fillMaxWidth().padding(top = 8.dp),
            textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            if (arabic) dhikr.sourceAr else dhikr.sourceEn,
            Modifier.fillMaxWidth().padding(top = 6.dp), textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
fun CounterButton(count: Int, target: Int, onCount: () -> Unit, modifier: Modifier = Modifier) {
    val fmt = LocalFmt.current
    val haptic = LocalHapticFeedback.current
    val done = count >= target
    val progress by animateFloatAsState(count.toFloat() / target, motionSpec(LocalMotion.current, bouncy = false), label = "count")
    val fill by animateColorAsState(
        if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer, label = "fill",
    )
    val ring = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.outlineVariant
    val label = stringResource(R.string.tap_to_count)
    val state = if (done) stringResource(R.string.completed) else stringResource(R.string.counted, fmt.number(count), fmt.number(target))
    Box(
        modifier
            .size(84.dp)
            .semantics { contentDescription = label; stateDescription = state }
            .springClick(enabled = !done) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onCount()
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = Stroke(5.dp.toPx(), cap = StrokeCap.Round)
            drawArc(track, 0f, 360f, false, style = stroke)
            drawArc(ring, -90f, 360f * progress.coerceIn(0f, 1f), false, style = stroke)
        }
        Box(Modifier.size(66.dp).clip(CircleShape).background(fill), contentAlignment = Alignment.Center) {
            if (done) Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.onPrimary)
            else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(fmt.number(count), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text("/ " + fmt.number(target), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
    }
}
