package com.personaldiscipline.assistant.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personaldiscipline.assistant.data.TaskDisplay
import com.personaldiscipline.assistant.data.TaskStatus
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class MainTab(val label: String) {
    TODAY("Today"),
    PRAYERS("Prayers"),
    GYM("Gym"),
    INSIGHTS("Insights"),
    CALENDAR("Calendar")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppShell(state: HomeState, viewModel: DisciplineViewModel) {
    var selectedTab by rememberSaveable { mutableStateOf(MainTab.TODAY.name) }
    var showSettings by remember { mutableStateOf(false) }
    var showAddTask by remember { mutableStateOf(false) }
    var showRoutineManager by remember { mutableStateOf(false) }
    var editingRoutineTask by remember { mutableStateOf<com.personaldiscipline.assistant.data.TaskDefinition?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val calendar by viewModel.calendar.collectAsStateWithLifecycle()
    val definitions by viewModel.definitions.collectAsStateWithLifecycle()
    val tab = runCatching { MainTab.valueOf(selectedTab) }.getOrDefault(MainTab.TODAY)
    val updateTaskStatus: (TaskDisplay, TaskStatus) -> Unit = { task, status ->
        viewModel.setStatus(task, status)
        scope.launch {
            val label = when (status) {
                TaskStatus.COMPLETED -> "completed"
                TaskStatus.SKIPPED -> "skipped"
                TaskStatus.MISSED -> "missed"
                TaskStatus.PENDING -> "pending"
            }
            val result = snackbarHostState.showSnackbar(
                "${task.occurrence.titleSnapshot}: $label",
                actionLabel = "Undo"
            )
            if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                viewModel.undoStatus(task, status)
            }
        }
    }

    androidx.compose.material3.Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (tab == MainTab.TODAY) {
                        Column {
                            val greeting = when (java.time.LocalTime.now().hour) {
                                in 5..11 -> "Good morning"
                                in 12..16 -> "Good afternoon"
                                in 17..21 -> "Good evening"
                                else -> "Welcome"
                            }
                            Text(
                                if (state.preferences.name.isBlank()) greeting else "$greeting, ${state.preferences.name}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(state.selectedDate.format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault())), style = MaterialTheme.typography.bodySmall)
                        }
                    } else {
                        Text(tab.label, fontWeight = FontWeight.SemiBold)
                    }
                },
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            NavigationBar {
                MainTab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { selectedTab = item.name },
                        icon = {
                            Icon(
                                when (item) {
                                    MainTab.TODAY -> Icons.Filled.Today
                                    MainTab.PRAYERS -> Icons.Filled.SelfImprovement
                                    MainTab.GYM -> Icons.Filled.FitnessCenter
                                    MainTab.INSIGHTS -> Icons.Filled.BarChart
                                    MainTab.CALENDAR -> Icons.Filled.CalendarMonth
                                },
                                contentDescription = item.label
                            )
                        },
                        label = { Text(item.label) }
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (tab == MainTab.TODAY) {
                androidx.compose.material3.ExtendedFloatingActionButton(
                    onClick = { showAddTask = true },
                    text = { Text("Add task") },
                    icon = { Text("+", style = MaterialTheme.typography.titleLarge) }
                )
            }
        }
    ) { padding ->
        when (tab) {
            MainTab.TODAY -> TodayScreen(
                state = state,
                viewModel = viewModel,
                modifier = Modifier.padding(padding),
                onComplete = { task -> updateTaskStatus(task, TaskStatus.COMPLETED) },
                onUpdateStatus = updateTaskStatus
            )
            MainTab.PRAYERS -> PrayerScreen(state, viewModel, Modifier.padding(padding), updateTaskStatus)
            MainTab.GYM -> GymScreen(Modifier.padding(padding))
            MainTab.INSIGHTS -> InsightsScreen(state, viewModel, Modifier.padding(padding))
            MainTab.CALENDAR -> CalendarScreen(
                selectedDate = state.selectedDate,
                calendar = calendar,
                onSelectDate = viewModel::selectDate,
                onOpenToday = { date ->
                    viewModel.selectDate(date)
                    selectedTab = MainTab.TODAY.name
                },
                modifier = Modifier.padding(padding)
            )
        }
    }

    if (showSettings) {
        SettingsDialog(
            name = state.preferences.name,
            theme = state.preferences.theme,
            onNameChange = viewModel::updateName,
            onThemeChange = viewModel::updateTheme,
            onManageTasks = { showSettings = false; showRoutineManager = true },
            onDismiss = { showSettings = false }
        )
    }
    if (showRoutineManager) {
        RoutineManagerSheet(
            definitions = definitions,
            onToggle = { definition, active -> viewModel.saveTask(definition.copy(active = active)) },
            onEdit = { definition ->
                showRoutineManager = false
                editingRoutineTask = definition
            },
            onDismiss = { showRoutineManager = false }
        )
    }
    editingRoutineTask?.let { task ->
        TaskEditorSheet(
            task = task,
            onSave = { updated -> viewModel.saveTask(updated); editingRoutineTask = null },
            onDismiss = { editingRoutineTask = null }
        )
    }
    if (showAddTask) {
        TaskEditorSheet(
            task = null,
            onSave = { task -> viewModel.saveTask(task); showAddTask = false },
            onDismiss = { showAddTask = false }
        )
    }
    state.message?.let { text ->
        LaunchedEffect(text) {
            snackbarHostState.showSnackbar(text)
            viewModel.consumeMessage()
        }
    }
}

@Composable
private fun SettingsDialog(
    name: String,
    theme: String,
    onNameChange: (String) -> Unit,
    onThemeChange: (String) -> Unit,
    onManageTasks: () -> Unit,
    onDismiss: () -> Unit
) {
    var nameDraft by remember(name) { mutableStateOf(name) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                androidx.compose.material3.OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text("Your name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Theme", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("SYSTEM" to "System", "LIGHT" to "Light", "DARK" to "Dark").forEach { (value, label) ->
                        TextButton(onClick = { onThemeChange(value) }) {
                            Text(if (theme == value) "✓ $label" else label)
                        }
                    }
                }
                TextButton(onClick = onManageTasks) { Text("Manage routine tasks") }
                Text("Your routines and reflections are stored locally on this device.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = { onNameChange(nameDraft); onDismiss() }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
