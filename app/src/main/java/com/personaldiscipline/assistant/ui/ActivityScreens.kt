package com.personaldiscipline.assistant.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.personaldiscipline.assistant.data.DaySummary
import com.personaldiscipline.assistant.data.DisplayStatus
import com.personaldiscipline.assistant.data.TaskDefinition
import com.personaldiscipline.assistant.data.TaskDisplay
import com.personaldiscipline.assistant.data.TaskStatus
import com.personaldiscipline.assistant.data.TrainingSplit
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val prayerNames = listOf("Fajr", "Zuhr", "Asr", "Maghrib", "Isha", "Tahajjud")

@Composable
fun PrayerScreen(
    state: HomeState,
    viewModel: DisciplineViewModel,
    modifier: Modifier = Modifier,
    onUpdateStatus: (TaskDisplay, TaskStatus) -> Unit
) {
    var editing by remember { mutableStateOf<TaskDefinition?>(null) }
    val prayers = prayerNames.mapNotNull { name ->
        state.tasks.firstOrNull { it.occurrence.titleSnapshot.startsWith(name, ignoreCase = true) }
    }
    val configuredUpcoming = prayers
        .mapNotNull { task ->
            val time = task.occurrence.scheduledTime?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
            if (time != null && time >= LocalTime.now() && task.occurrence.status != TaskStatus.COMPLETED.name) task to time else null
        }
        .minByOrNull { it.second }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Daily prayers", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text("${prayers.count { it.occurrence.status == TaskStatus.COMPLETED.name }} of ${prayerNames.size} recorded as complete")
                    Text(
                        configuredUpcoming?.let { "Next: ${it.first.occurrence.titleSnapshot} at ${formatClock(it.second)}" }
                            ?: "Set prayer times to see the next prayer countdown.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        items(count = prayerNames.size) { index ->
            val name = prayerNames[index]
            val task = prayers.firstOrNull { it.occurrence.titleSnapshot.startsWith(name, ignoreCase = true) }
            Card {
                Row(
                    Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(name, fontWeight = FontWeight.SemiBold)
                        Text(
                            task?.occurrence?.scheduledTime?.let { "Configured: ${runCatching { formatClock(LocalTime.parse(it)) }.getOrDefault(it)}" }
                                ?: "Time not set",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            task?.let { statusLabel(it.displayStatus) } ?: "No task scheduled for this date",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (task != null) {
                        TextButton(onClick = { editing = task.definition }) { Text("Time") }
                        Button(
                            onClick = {
                                onUpdateStatus(
                                    task,
                                    if (task.occurrence.status == TaskStatus.COMPLETED.name) TaskStatus.PENDING else TaskStatus.COMPLETED
                                )
                            },
                            enabled = task.occurrence.status != TaskStatus.MISSED.name
                        ) {
                            Text(if (task.occurrence.status == TaskStatus.COMPLETED.name) "Undo" else "Done")
                        }
                    } else {
                        Text("—", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item {
            Text(
                "Prayer times are optional and remain unset until you configure them. No location or internet access is used.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    editing?.let { task ->
        TaskEditorSheet(task, { updated -> viewModel.saveTask(updated); editing = null }, { editing = null })
    }
}

@Composable
fun GymScreen(modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Seven-day training cycle", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text("Cycle outline is available; exercise logging is not enabled because the referenced workout plan was not included.")
                }
            }
        }
        lazyItems(TrainingSplit.days) { day ->
            Card {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Day ${day.day}", modifier = Modifier.weight(0.23f), fontWeight = FontWeight.SemiBold)
                    Column(Modifier.weight(0.77f)) {
                        Text(day.title, fontWeight = FontWeight.Medium)
                        Text(if (day.restDay) "Recovery day" else "Training day", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        item {
            Text(
                "Exercise names, sets, reps, rest intervals, and recovery instructions are intentionally not invented. Add the original plan before starting workout logging.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun InsightsScreen(state: HomeState, viewModel: DisciplineViewModel, modifier: Modifier = Modifier) {
    val summary = state.summary
    var rating by remember(state.selectedDate, state.review) { mutableStateOf(state.review?.rating ?: 3) }
    var wentWell by remember(state.selectedDate, state.review) { mutableStateOf(state.review?.wentWell.orEmpty()) }
    var improve by remember(state.selectedDate, state.review) { mutableStateOf(state.review?.improveTomorrow.orEmpty()) }
    var notes by remember(state.selectedDate, state.review) { mutableStateOf(state.review?.personalNotes.orEmpty()) }
    val percent = summary.completionPercent
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Daily overview", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text("${state.selectedDate.format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault()))}: $percent% complete")
                    Text("${summary.completed} completed · ${summary.missed} missed · ${summary.skipped} skipped · ${summary.total} scheduled")
                    Text(
                        if (summary.total == 0) "Your saved routine progress will appear here."
                        else if (percent >= 80) "A strong day. Keep the routine sustainable."
                        else "Choose one small priority to make tomorrow easier.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
        item {
            Card {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Daily reflection", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text("How did today feel?  $rating / 5")
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..5).forEach { score ->
                            TextButton(onClick = { rating = score }) { Text(if (rating == score) "● $score" else "$score") }
                        }
                    }
                    OutlinedTextField(wentWell, { wentWell = it }, label = { Text("What went well?") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(improve, { improve = it }, label = { Text("What could improve tomorrow?") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(notes, { notes = it }, label = { Text("Private notes") }, modifier = Modifier.fillMaxWidth())
                    Button(onClick = { viewModel.saveReview(rating, wentWell, improve, notes) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Save reflection")
                    }
                    Text("Reflections are stored locally on this device.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun CalendarScreen(
    selectedDate: LocalDate,
    calendar: Map<String, DaySummary>,
    onSelectDate: (LocalDate) -> Unit,
    onOpenToday: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    var visibleMonth by remember { mutableStateOf(YearMonth.from(selectedDate)) }
    val first = visibleMonth.atDay(1)
    val offset = first.dayOfWeek.value - 1
    val totalCells = ((offset + visibleMonth.lengthOfMonth() + 6) / 7) * 7
    val cells = (0 until totalCells).map { index ->
        val day = index - offset + 1
        if (day in 1..visibleMonth.lengthOfMonth()) visibleMonth.atDay(day) else null
    }
    Column(modifier = modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { visibleMonth = visibleMonth.minusMonths(1) }) { Text("‹") }
            Text(visibleMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")), modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
            TextButton(onClick = { visibleMonth = visibleMonth.plusMonths(1) }) { Text("›") }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach { Text(it, style = MaterialTheme.typography.labelMedium) }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            modifier = Modifier.fillMaxWidth().height(280.dp),
            userScrollEnabled = false,
            contentPadding = PaddingValues(2.dp)
        ) {
            items(count = cells.size) { index ->
                val date = cells[index]
                if (date == null) {
                    Box(Modifier.size(42.dp))
                } else {
                    val summary = calendar[date.toString()]
                    val isSelected = date == selectedDate
                    val background = when {
                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                        summary == null || summary.total == 0 -> MaterialTheme.colorScheme.surface
                        summary.completionPercent >= 80 -> Color(0xFFDCEFE4)
                        summary.completionPercent >= 50 -> Color(0xFFFFF0CF)
                        else -> Color(0xFFF9DEDC)
                    }
                    Box(
                        Modifier.padding(2.dp).size(38.dp).background(background, MaterialTheme.shapes.small)
                            .clickable { onSelectDate(date) },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.bodySmall)
                            if (summary != null && summary.total > 0) {
                                Text("${summary.completionPercent}%", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Legend(Color(0xFFDCEFE4), "80%+")
            Legend(Color(0xFFFFF0CF), "50–79%")
            Legend(Color(0xFFF9DEDC), "Below 50%")
        }
        val summary = calendar[selectedDate.toString()]
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(selectedDate.format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault())), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    summary?.let { "${it.total} tasks · ${it.completed} completed · ${it.missed} missed · ${it.skipped} skipped · ${it.completionPercent}% complete" }
                        ?: "No saved task history for this date.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(onClick = { onOpenToday(selectedDate) }, modifier = Modifier.fillMaxWidth()) { Text("Open this date") }
            }
        }
    }
}

@Composable
private fun Legend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(12.dp).background(color, MaterialTheme.shapes.extraSmall))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

private fun formatClock(time: LocalTime): String =
    time.format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))

private fun statusLabel(status: DisplayStatus): String = when (status) {
    DisplayStatus.UPCOMING -> "Upcoming"
    DisplayStatus.DUE_NOW -> "Due now"
    DisplayStatus.OVERDUE -> "Overdue"
    DisplayStatus.PENDING -> "Pending"
    DisplayStatus.COMPLETED -> "Completed"
    DisplayStatus.SKIPPED -> "Skipped"
    DisplayStatus.MISSED -> "Missed"
}
