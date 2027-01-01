package com.agon.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agon.app.R
import com.agon.app.data.Cities
import com.agon.app.data.HomeSection
import com.agon.app.data.Settings
import com.agon.app.ui.components.LocalMotion
import com.agon.app.ui.components.motionSpec
import com.agon.app.ui.components.springClick
import com.agon.app.viewmodel.AppViewModel
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CitySheet(settings: Settings, vm: AppViewModel, onDismiss: () -> Unit) {
    val arabic = LocalConfiguration.current.locales[0].language == "ar"
    val locating by vm.locating.collectAsStateWithLifecycle()
    val locate = rememberLocate(vm)
    var query by rememberSaveable { mutableStateOf("") }
    val cities = remember(query) {
        fun norm(s: String) = s.lowercase().replace(Regex("[أإآ]"), "ا").replace('ة', 'ه').replace('ى', 'ي')
        val q = norm(query.trim())
        Cities.all.filter { c -> listOf(c.ar, c.en, c.govAr, c.govEn).any { norm(it).contains(q) } }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxHeight(0.9f).padding(horizontal = 20.dp)) {
            Text(stringResource(R.string.choose_city), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(12.dp))
            Button(onClick = locate, enabled = !locating, modifier = Modifier.fillMaxWidth()) {
                if (locating) CircularProgressIndicator(Modifier.width(20.dp).height(20.dp), strokeWidth = 2.dp)
                else Icon(Icons.Rounded.MyLocation, null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(if (locating) R.string.locating else R.string.use_my_location))
            }
            if (settings.useGps) Text(
                stringResource(R.string.near_city, settings.city.name(arabic)),
                Modifier.padding(top = 6.dp), color = MaterialTheme.colorScheme.primary,
            )
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                placeholder = { Text(stringResource(R.string.search_city)) },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true, shape = RoundedCornerShape(18.dp),
            )
            if (cities.isEmpty()) Text(stringResource(R.string.no_results), Modifier.padding(16.dp))
            LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
                items(cities, key = { it.id }) { city ->
                    val selected = !settings.useGps && settings.cityId == city.id
                    ListItem(
                        headlineContent = { Text(city.name(arabic)) },
                        supportingContent = { Text(city.governorate(arabic)) },
                        trailingContent = { if (selected) Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary) },
                        colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                        modifier = Modifier.springClick { vm.setCity(city.id); onDismiss() },
                    )
                }
            }
        }
    }
}

fun sectionTitleRes(s: HomeSection) = when (s) {
    HomeSection.TIMES -> R.string.section_times
    HomeSection.ADHKAR -> R.string.section_adhkar
    HomeSection.QIBLA -> R.string.section_qibla
}

/** Long-press and drag to reorder; arrow buttons give the same result for accessibility. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArrangeSheet(settings: Settings, vm: AppViewModel, onDismiss: () -> Unit) {
    var order by remember(settings.homeOrder) { mutableStateOf(settings.homeOrder) }
    val rowHeight = 72.dp
    val rowPx = with(LocalDensity.current) { rowHeight.toPx() }
    val level = LocalMotion.current
    var dragged by remember { mutableStateOf<HomeSection?>(null) }
    var dragY by remember { mutableFloatStateOf(0f) }

    fun move(section: HomeSection, to: Int) {
        val list = order.toMutableList()
        list.remove(section)
        list.add(to.coerceIn(0, list.size), section)
        order = list
        vm.setHomeOrder(list)
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 24.dp)) {
            Text(stringResource(R.string.arrange_home), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.arrange_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            // Children keep a stable composition order while their visual position animates.
            androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().height(rowHeight * order.size)) {
                HomeSection.entries.forEach { section ->
                    key(section) {
                        val index = order.indexOf(section)
                        val isDragged = dragged == section
                        val position = remember { Animatable(index * rowPx) }
                        val scope = rememberCoroutineScope()
                        val currentIndex by rememberUpdatedState(index)
                        LaunchedEffect(index, isDragged) { if (!isDragged) position.animateTo(index * rowPx, motionSpec(level)) }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isDragged) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                            shadowElevation = if (isDragged) 10.dp else 0.dp,
                            modifier = Modifier
                                .fillMaxWidth().height(rowHeight).padding(vertical = 4.dp)
                                .zIndex(if (isDragged) 1f else 0f)
                                .graphicsLayer {
                                    translationY = if (isDragged) dragY else position.value
                                    val s = if (isDragged) 1.03f else 1f
                                    scaleX = s; scaleY = s
                                }
                                .pointerInput(section) {
                                    val finish = {
                                        scope.launch {
                                            position.snapTo(dragY)
                                            dragged = null
                                        }
                                        Unit
                                    }
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { dragY = currentIndex * rowPx; dragged = section },
                                        onDragEnd = finish, onDragCancel = finish,
                                    ) { change, amount ->
                                        change.consume()
                                        // The pointer moves with the row itself, so local deltas are scale-free.
                                        dragY = (dragY + amount.y).coerceIn(0f, rowPx * (order.size - 1))
                                        val target = (dragY / rowPx).roundToInt()
                                        if (target != currentIndex) move(section, target)
                                    }
                                },
                        ) {
                            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.DragHandle, null)
                                Text(stringResource(sectionTitleRes(section)), Modifier.weight(1f).padding(horizontal = 12.dp))
                                IconButton(onClick = { move(section, index - 1) }, enabled = index > 0) {
                                    Icon(Icons.Rounded.KeyboardArrowUp, stringResource(R.string.move_up))
                                }
                                IconButton(onClick = { move(section, index + 1) }, enabled = index < order.lastIndex) {
                                    Icon(Icons.Rounded.KeyboardArrowDown, stringResource(R.string.move_down))
                                }
                            }
                        }
                    }
                }
            }
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                Text(stringResource(R.string.done))
            }
        }
    }
}
