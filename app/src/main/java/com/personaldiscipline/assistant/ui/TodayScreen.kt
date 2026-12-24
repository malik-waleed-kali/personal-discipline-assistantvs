package com.personaldiscipline.assistant.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.personaldiscipline.assistant.data.DefaultRoutine
import com.personaldiscipline.assistant.data.DisplayStatus
import com.personaldiscipline.assistant.data.TaskDefinition
import com.personaldiscipline.assistant.data.TaskDisplay
import com.personaldiscipline.assistant.data.TaskStatus
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TodayScreen(
    state: HomeState,
    viewModel: DisciplineViewModel,
    modifier: Modifier = Modifier,
    onComplete: (TaskDisplay) -> Unit,
    onUpdateStatus: (TaskDisplay, TaskStatus) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }
    var editing by remember { mutableStateOf<TaskDefinition?>(null) }
    var deleting by remember { mutableStateOf<TaskDisplay?>(null) }
    val expanded = remember { mutableStateMapOf<String, Boolean>() }

    val filtered = state.tasks.filter { task ->
        val matchesSearch = search.isBlank() ||
            task.occurrence.titleSnapshot.contains(search, ignoreCase = true) ||
            task.occurrence.descriptionSnapshot.contains(search, ignoreCase = true) ||
            task.occurrence.categorySnapshot.contains(search, ignoreCase = true)
        val matchesStatus = when (selectedFilter) {
            "Completed" -> task.displayStatus == DisplayStatus.COMPLETED
            "Upcoming" -> task.displayStatus == DisplayStatus.UPCOMING
            "Overdue" -> task.displayStatus == DisplayStatus.OVERDUE
            "Missed" -> task.displayStatus == DisplayStatus.MISSED
            "Skipped" -> task.displayStatus == DisplayStatus.SKIPPED
            else -> true
        }
        matchesSearch && matchesStatus
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = { viewModel.moveDate(-1) }) { Text("‹ Previous") }
                TextButton(onClick = { viewModel.selectDate(java.time.LocalDate.now()) }) { Text("Today") }
                TextButton(onClick = { viewModel.moveDate(1) }) { Text("Next ›") }
            }
        }
        item {
            ProgressCard(state)
        }

        val next = state.tasks.firstOrNull {
            it.occurrence.status == TaskStatus.PENDING.name &&
                it.displayStatus != DisplayStatus.MISSED &&
                it.displayStatus != DisplayStatus.OVERDUE
        }
        if (next != null) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(if (next.displayStatus == DisplayStatus.DUE_NOW) "Right now" else "Up next", style = MaterialTheme.typography.labelLarge)
                        Text(next.occurrence.titleSnapshot, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Text(
                            listOfNotNull(
                                next.occurrence.scheduledTime?.let(::formatTime),
                                next.occurrence.prioritySnapshot.takeIf { it != "Normal" }?.let { "$it priority" }
                            ).joinToString(" · ").ifBlank { "Time not set" },
                            style = MaterialTheme.typography.bodyMedium
                        )
                        OutlinedButton(onClick = { onComplete(next) }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Filled.Check, contentDescription = null)
                            Text("  Complete")
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Search tasks") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("All", "Upcoming", "Overdue", "Completed", "Skipped", "Missed")) { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter) }
                    )
                }
            }
        }

        val orderedSections = DefaultRoutine.sections + filtered.map { it.occurrence.sectionSnapshot }.distinct().filter { it !in DefaultRoutine.sections }
        orderedSections.forEach { section ->
            val sectionTasks = filtered.filter { it.occurrence.sectionSnapshot == section }
            if (sectionTasks.isNotEmpty()) {
                item(key = "header-$section") {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { expanded[section] = !(expanded[section] ?: true) }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(section, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text("${sectionTasks.count { it.occurrence.status == TaskStatus.COMPLETED.name }}/${sectionTasks.size}", style = MaterialTheme.typography.labelMedium)
                        Icon(
                            if (expanded[section] == false) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                            contentDescription = if (expanded[section] == false) "Expand $section" else "Collapse $section"
                        )
                    }
                }
                if (expanded[section] != false) {
                    items(sectionTasks, key = { it.occurrence.id }) { task ->
                        TaskCard(
                            task = task,
                            onComplete = { onComplete(task) },
                            onStatus = { onUpdateStatus(task, it) },
                            onEdit = { editing = task.definition },
                            onDelete = { deleting = task },
                            onMoveUp = { viewModel.reorder(task, -1) },
                            onMoveDown = { viewModel.reorder(task, 1) }
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Text(
                    if (state.tasks.isEmpty()) "No routine tasks for this date. Add a task to get started."
                    else "No tasks match your search or filter.",
                    modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    editing?.let { task ->
        TaskEditorSheet(task, { updated -> viewModel.saveTask(updated); editing = null }, { editing = null })
    }
    deleting?.let { task ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Disable this task?") },
            text = { Text("Are you sure you want to delete this task? Past records will be preserved; future occurrences will stop.") },
            confirmButton = {
                TextButton(onClick = { viewModel.archiveTask(task.definition.id); deleting = null }) { Text("Disable task") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ProgressCard(state: HomeState) {
    val summary = state.summary
    val percentage = summary.completionPercent
    Card {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(progress = { percentage / 100f }, trackColor = MaterialTheme.colorScheme.surfaceVariant)
                Text("$percentage%", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Today's progress", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("${summary.completed} completed · ${summary.total} tasks", style = MaterialTheme.typography.bodyMedium)
                Text("${summary.missed} missed · ${state.tasks.count { it.displayStatus == DisplayStatus.OVERDUE }} overdue", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun TaskCard(
    task: TaskDisplay,
    onComplete: () -> Unit,
    onStatus: (TaskStatus) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    val statusText = when (task.displayStatus) {
        DisplayStatus.UPCOMING -> "Upcoming"
        DisplayStatus.DUE_NOW -> "Due now"
        DisplayStatus.OVERDUE -> "Overdue"
        DisplayStatus.PENDING -> "Pending"
        DisplayStatus.COMPLETED -> "Completed"
        DisplayStatus.SKIPPED -> "Skipped"
        DisplayStatus.MISSED -> "Missed"
    }
    Card(
        modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
        colors = CardDefaults.cardColors(
            containerColor = if (task.displayStatus == DisplayStatus.COMPLETED) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(task.occurrence.titleSnapshot, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(
                    listOfNotNull(
                        task.occurrence.scheduledTime?.let(::formatTime),
                        task.occurrence.categorySnapshot,
                        statusText
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (task.occurrence.status != TaskStatus.COMPLETED.name) {
                IconButton(onClick = onComplete) {
                    Icon(Icons.Filled.Check, contentDescription = "Complete ${task.occurrence.titleSnapshot}")
                }
            } else {
                Text("✓", modifier = Modifier.padding(horizontal = 10.dp), color = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = "More actions for ${task.occurrence.titleSnapshot}")
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(text = { Text("Mark pending") }, onClick = { onStatus(TaskStatus.PENDING); menuOpen = false })
                DropdownMenuItem(text = { Text("Mark skipped") }, onClick = { onStatus(TaskStatus.SKIPPED); menuOpen = false })
                DropdownMenuItem(text = { Text("Mark missed") }, onClick = { onStatus(TaskStatus.MISSED); menuOpen = false })
                DropdownMenuItem(text = { Text("Edit task") }, onClick = { onEdit(); menuOpen = false })
                DropdownMenuItem(text = { Text("Disable task") }, onClick = { onDelete(); menuOpen = false })
            }
        }
        if (expanded) {
            Divider()
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (task.occurrence.descriptionSnapshot.isNotBlank()) Text(task.occurrence.descriptionSnapshot)
                Text(
                    "Priority: ${task.occurrence.prioritySnapshot} · ${if (task.occurrence.mandatorySnapshot) "Essential" else "Optional"}",
                    style = MaterialTheme.typography.bodySmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = onMoveUp) { Text("Move up") }
                    TextButton(onClick = onMoveDown) { Text("Move down") }
                    TextButton(onClick = onEdit) { Text("Edit") }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorSheet(
    task: TaskDefinition?,
    onSave: (TaskDefinition) -> Unit,
    onDismiss: () -> Unit
) {
    val default = task ?: TaskDefinition(title = "", section = DefaultRoutine.EARLY_MORNING, sortOrder = 100)
    var title by remember(task) { mutableStateOf(default.title) }
    var description by remember(task) { mutableStateOf(default.description) }
    var category by remember(task) { mutableStateOf(default.category) }
    var section by remember(task) { mutableStateOf(default.section) }
    var scheduledTime by remember(task) { mutableStateOf(default.scheduledTime.orEmpty()) }
    var deadlineTime by remember(task) { mutableStateOf(default.deadlineTime.orEmpty()) }
    var priority by remember(task) { mutableStateOf(default.priority) }
    var repeatDays by remember(task) { mutableStateOf(default.repeatDays) }
    var duration by remember(task) { mutableStateOf(default.durationMinutes?.toString().orEmpty()) }
    var mandatory by remember(task) { mutableStateOf(default.mandatory) }
    var active by remember(task) { mutableStateOf(default.active) }
    var error by remember { mutableStateOf<String?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(if (task == null) "Add task" else "Edit task", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(title, { title = it }, label = { Text("Task name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(description, { description = it }, label = { Text("Description / notes") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(category, { category = it }, label = { Text("Category") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(section, { section = it }, label = { Text("Section") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(scheduledTime, { scheduledTime = it }, label = { Text("Start (HH:mm)") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(deadlineTime, { deadlineTime = it }, label = { Text("Deadline (HH:mm)") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(duration, { duration = it.filter(Char::isDigit) }, label = { Text("Duration (min)") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(priority, { priority = it }, label = { Text("Priority") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            OutlinedTextField(
                repeatDays,
                { repeatDays = it },
                label = { Text("Repeat days (1=Mon … 7=Sun)") },
                supportingText = { Text("Comma-separated days; leave as 1,2,3,4,5,6,7 for daily.") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = mandatory, onCheckedChange = { mandatory = it })
                Text("Essential task")
                Spacer(Modifier.weight(1f))
                Checkbox(checked = active, onCheckedChange = { active = it })
                Text("Enabled")
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                TextButton(onClick = {
                    val parsedTime = parseOptionalTime(scheduledTime)
                    val parsedDeadline = parseOptionalTime(deadlineTime)
                    val dayInputs = repeatDays.split(",").map { it.trim() }
                    val days = dayInputs.mapNotNull { it.toIntOrNull() }
                    val durationValue = duration.toIntOrNull()
                    if (title.isBlank()) {
                        error = "Enter a task name."
                    } else if (scheduledTime.isNotBlank() && parsedTime == null || deadlineTime.isNotBlank() && parsedDeadline == null) {
                        error = "Use 24-hour time, such as 06:30."
                    } else if (
                        dayInputs.isEmpty() || dayInputs.any { input ->
                            val day = input.toIntOrNull()
                            day == null || day !in 1..7
                        } ||
                        days.isEmpty()
                    ) {
                        error = "Repeat days must be between 1 and 7."
                    } else if (duration.isNotBlank() && durationValue == null) {
                        error = "Enter a valid duration in minutes."
                    } else {
                        onSave(
                            default.copy(
                                title = title.trim(),
                                description = description.trim(),
                                category = category.trim().ifBlank { "Routine" },
                                section = section.trim().ifBlank { DefaultRoutine.EARLY_MORNING },
                                scheduledTime = parsedTime?.format(DateTimeFormatter.ofPattern("HH:mm")),
                                deadlineTime = parsedDeadline?.format(DateTimeFormatter.ofPattern("HH:mm")),
                                priority = priority.trim().ifBlank { "Normal" },
                                repeatDays = days.distinct().sorted().joinToString(","),
                                durationMinutes = durationValue,
                                mandatory = mandatory,
                                active = active
                            )
                        )
                    }
                }) { Text("Save") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineManagerSheet(
    definitions: List<TaskDefinition>,
    onToggle: (TaskDefinition, Boolean) -> Unit,
    onEdit: (TaskDefinition) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ordered = definitions.sortedWith(
        compareBy<TaskDefinition>(
            { DefaultRoutine.sections.indexOf(it.section).let { index -> if (index < 0) Int.MAX_VALUE else index } },
            { it.sortOrder },
            { it.id }
        )
    )
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Text("Routine tasks", style = MaterialTheme.typography.headlineSmall)
            Text("Enable or disable tasks; existing history is kept.", style = MaterialTheme.typography.bodySmall)
            androidx.compose.foundation.lazy.LazyColumn(
                modifier = Modifier.fillMaxWidth().height(520.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 8.dp)
            ) {
                items(ordered, key = { it.id }) { definition ->
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = definition.active,
                            onCheckedChange = { onToggle(definition, it) }
                        )
                        Column(Modifier.weight(1f)) {
                            Text(definition.title, style = MaterialTheme.typography.bodyMedium)
                            Text(definition.section, style = MaterialTheme.typography.labelSmall)
                        }
                        TextButton(onClick = { onEdit(definition) }) { Text("Edit") }
                    }
                    Divider()
                }
            }
        }
    }
}

private fun parseOptionalTime(value: String): LocalTime? =
    if (value.isBlank()) null else runCatching { LocalTime.parse(value.trim()) }.getOrNull()

private fun formatTime(value: String): String =
    runCatching { LocalTime.parse(value).format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())) }
        .getOrDefault(value)
