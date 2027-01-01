package com.agon.app.ui.components

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import com.agon.app.data.MotionLevel
import com.agon.app.util.Fmt

val LocalMotion = staticCompositionLocalOf { MotionLevel.FULL }
val LocalFmt = staticCompositionLocalOf { Fmt(arabic = true, eastern = true, h24 = false) }

/** One place that maps the motion preference to physics. */
fun <T> motionSpec(level: MotionLevel, bouncy: Boolean = true): FiniteAnimationSpec<T> = when (level) {
    MotionLevel.FULL -> spring(
        dampingRatio = if (bouncy) 0.62f else Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )
    MotionLevel.CALM -> tween(220)
    MotionLevel.NONE -> snap()
}

/** Clickable with an elastic press-down effect on top of the normal ripple. */
fun Modifier.springClick(
    enabled: Boolean = true,
    role: Role = Role.Button,
    onClickLabel: String? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val level = LocalMotion.current
    val scale by animateFloatAsState(
        if (pressed && level == MotionLevel.FULL) 0.95f else 1f, motionSpec(level), label = "press",
    )
    graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(source, LocalIndication.current, enabled, onClickLabel, role, onClick)
}
