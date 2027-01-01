package com.agon.app.ui.components

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

data class NavItem(val route: String, val label: String, val icon: ImageVector)

/** Frosted "liquid glass": blurs what is behind it (Android 12+), with a tinted fallback below that. */
@Composable
fun Modifier.liquidGlass(backdrop: GraphicsLayer, radius: Int = 32): Modifier {
    var position by remember { mutableStateOf(Offset.Zero) }
    val blurLayer = rememberGraphicsLayer()
    val density = LocalDensity.current.density
    val blurs = Build.VERSION.SDK_INT >= 31
    val tint = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (blurs) 0.80f else 0.96f)
    val shape = RoundedCornerShape(radius.dp)
    return onGloballyPositioned { position = it.positionInRoot() }
        .clip(shape)
        .drawBehind {
            if (blurs) {
                blurLayer.renderEffect = BlurEffect(22f * density, 22f * density, TileMode.Clamp)
                blurLayer.record { translate(-position.x, -position.y) { drawLayer(backdrop) } }
                drawLayer(blurLayer)
            }
        }
        .background(tint)
        .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent)))
        .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.04f), Color.White.copy(alpha = 0.22f))), shape)
}

/**
 * Floating navigation with a droplet indicator. Tap an item, or drag along the bar and
 * release: the droplet follows the finger and settles on the nearest section.
 */
@Composable
fun GlassNav(
    items: List<NavItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    backdrop: GraphicsLayer,
    vertical: Boolean,
    modifier: Modifier = Modifier,
) {
    val level = LocalMotion.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scope = rememberCoroutineScope()
    val indicator = remember { Animatable(selected.toFloat()) }
    var dragging by remember { mutableStateOf(false) }
    val current by rememberUpdatedState(selected)
    val select by rememberUpdatedState(onSelect)
    LaunchedEffect(selected, level) { indicator.animateTo(selected.toFloat(), motionSpec(level)) }

    val sizeModifier = if (vertical) Modifier.width(88.dp).heightIn(max = 400.dp).fillMaxHeight() else Modifier.fillMaxWidth().height(72.dp)
    BoxWithConstraints(modifier.then(sizeModifier).liquidGlass(backdrop).padding(6.dp)) {
        val cellW = if (vertical) maxWidth else maxWidth / items.size
        val cellH = if (vertical) maxHeight / items.size else maxHeight
        val cellPx = with(LocalDensity.current) { (if (vertical) cellH else cellW).toPx() }
        val direction = if (!vertical && rtl) -1f else 1f
        val end: () -> Unit = {
            dragging = false
            val target = indicator.value.roundToInt().coerceIn(0, items.lastIndex)
            scope.launch { indicator.animateTo(target.toFloat(), motionSpec(level)) }
            if (target != current) select(target)
        }
        val drag = Modifier.pointerInput(vertical, cellPx, direction) {
            val move: (Float) -> Unit = { amount ->
                scope.launch { indicator.snapTo((indicator.value + amount * direction / cellPx).coerceIn(0f, items.lastIndex.toFloat())) }
            }
            if (vertical) detectVerticalDragGestures(onDragStart = { dragging = true }, onDragEnd = end, onDragCancel = end) { change, amount ->
                change.consume(); move(amount)
            } else detectHorizontalDragGestures(onDragStart = { dragging = true }, onDragEnd = end, onDragCancel = end) { change, amount ->
                change.consume(); move(amount)
            }
        }
        // Droplet (offset is mirrored automatically in right-to-left layouts).
        Box(
            Modifier
                .offset(
                    x = if (vertical) 0.dp else cellW * indicator.value,
                    y = if (vertical) cellH * indicator.value else 0.dp,
                )
                .size(cellW, cellH)
                .padding(if (dragging) 0.dp else 2.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = if (dragging) 0.30f else 0.18f))
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(26.dp)),
        )
        val cells: @Composable (Modifier, Int) -> Unit = { cellModifier, index ->
            val item = items[index]
            val active = index == selected
            val color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            Column(
                cellModifier.selectable(active, remember { MutableInteractionSource() }, null, role = Role.Tab) { onSelect(index) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(item.icon, contentDescription = null, tint = color)
                Text(item.label, color = color, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            }
        }
        if (vertical) Column(Modifier.fillMaxSize().then(drag)) { items.indices.forEach { cells(Modifier.weight(1f).fillMaxWidth(), it) } }
        else Row(Modifier.fillMaxSize().then(drag)) { items.indices.forEach { cells(Modifier.weight(1f).fillMaxHeight(), it) } }
    }
}
