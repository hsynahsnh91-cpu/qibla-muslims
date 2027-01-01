package com.agon.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.agon.app.R
import com.agon.app.data.Adhkar
import com.agon.app.data.DhikrCategory
import com.agon.app.data.Settings
import com.agon.app.ui.components.AppCard
import com.agon.app.ui.components.LocalFmt
import com.agon.app.util.SyriaTime
import com.agon.app.viewmodel.AppViewModel

@Composable
fun AdhkarScreen(settings: Settings, vm: AppViewModel, padding: PaddingValues) {
    val fmt = LocalFmt.current
    val now by rememberNow()
    val local = SyriaTime.now(now)
    val day = local.toLocalDate().toString()
    var category by rememberSaveable { mutableStateOf(if (local.hour < 12) DhikrCategory.MORNING else DhikrCategory.EVENING) }
    val list = Adhkar.of(category)
    val counts = if (settings.dhikrDay == day) settings.dhikrCounts else emptyMap()
    val done = list.count { (counts[it.id] ?: 0) >= it.repeat }

    ScreenColumn(padding) {
        item {
            Text(stringResource(R.string.nav_adhkar), style = MaterialTheme.typography.headlineMedium)
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DhikrCategory.entries.forEach {
                    FilterChip(selected = it == category, onClick = { category = it }, label = { Text(stringResource(categoryRes(it))) })
                }
            }
            LinearProgressIndicator(progress = { done.toFloat() / list.size }, Modifier.fillMaxWidth().padding(top = 8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.progress_done, fmt.number(done), fmt.number(list.size)),
                    Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = { vm.resetDhikr(list.map { it.id }) }, enabled = list.any { (counts[it.id] ?: 0) > 0 }) {
                    Icon(Icons.Rounded.Refresh, null)
                    Text(stringResource(R.string.reset))
                }
            }
        }
        items(list.size, key = { list[it].id }) { i ->
            val dhikr = list[i]
            val count = counts[dhikr.id] ?: 0
            AppCard {
                DhikrText(dhikr)
                Box(Modifier.fillMaxWidth().padding(top = 12.dp), contentAlignment = Alignment.Center) {
                    CounterButton(count, dhikr.repeat, { vm.setDhikrCount(day, dhikr.id, count + 1) })
                }
            }
        }
    }
}
