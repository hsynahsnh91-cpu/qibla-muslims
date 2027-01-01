package com.agon.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.agon.app.R
import com.agon.app.data.Settings
import com.agon.app.domain.Prayer
import com.agon.app.ui.components.AppCard
import com.agon.app.ui.components.LocalFmt
import com.agon.app.ui.components.SectionTitle
import com.agon.app.util.SyriaTime
import com.agon.app.util.hijriOf
import com.agon.app.util.prayerNameRes
import com.agon.app.viewmodel.AppViewModel
import java.time.LocalDate

@Composable
fun TimesScreen(settings: Settings, vm: AppViewModel, padding: PaddingValues) {
    val fmt = LocalFmt.current
    val now by rememberNow()
    val today = SyriaTime.now(now).toLocalDate()
    var selectedDay by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    val selected = LocalDate.ofEpochDay(selectedDay)
    val toggle = rememberAlarmToggle(vm)
    val times = remember(settings.latitude, settings.longitude, settings.params, selected) { dayTimes(settings, selected) }
    val month = remember(settings.latitude, settings.longitude, settings.params, selected.year, selected.monthValue) {
        (1..selected.lengthOfMonth()).map { selected.withDayOfMonth(it) }.map { it to dayTimes(settings, it) }
    }
    val hijri = hijriOf(selected, settings.hijriOffset)
    val months = stringArrayResource(R.array.hijri_months)

    ScreenColumn(padding) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { selectedDay-- }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, stringResource(R.string.previous)) }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(fmt.date(selected), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                    Text(
                        "${fmt.number(hijri.day)} ${months[hijri.month]} ${fmt.number(hijri.year)}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { selectedDay++ }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, stringResource(R.string.next)) }
            }
            if (selected != today) TextButton(onClick = { selectedDay = today.toEpochDay() }, Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.today))
            }
        }
        item { TimesCard(times, null, settings.alarms, toggle, title = fmt.date(selected, "EEEE")) }
        item {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { selectedDay = selected.minusMonths(1).toEpochDay() }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, stringResource(R.string.previous))
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        SectionTitle(stringResource(R.string.monthly))
                        Text(fmt.date(selected, "MMMM yyyy"))
                    }
                    IconButton(onClick = { selectedDay = selected.plusMonths(1).toEpochDay() }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, stringResource(R.string.next))
                    }
                }
                Spacer(Modifier.height(8.dp))
                TableRow(listOf(stringResource(R.string.day)) + Prayer.entries.map { stringResource(prayerNameRes(it)) }, header = true)
            }
        }
        items(month.size, key = { month[it].first.toEpochDay() }) { i ->
            val (date, t) = month[i]
            val color = when {
                date == selected -> MaterialTheme.colorScheme.primaryContainer
                i % 2 == 0 -> MaterialTheme.colorScheme.surfaceContainer
                else -> Color.Transparent
            }
            TableRow(
                listOf(fmt.number(date.dayOfMonth)) + Prayer.entries.map { fmt.clock(t[it]) },
                header = date == today,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(color).clickable { selectedDay = date.toEpochDay() },
            )
        }
    }
}

@Composable
private fun TableRow(cells: List<String>, header: Boolean, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 40.dp).padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        cells.forEach {
            Text(
                it, Modifier.weight(1f), textAlign = TextAlign.Center, maxLines = 1, softWrap = false,
                style = if (header) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall,
                color = if (header) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
