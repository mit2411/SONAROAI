package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.TaskItem
import com.example.data.model.TaskPriority
import com.example.data.model.UiState
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.GlassCard
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OnEmerald
import com.example.ui.theme.SonicCoral
import com.example.ui.theme.SonicCyan
import com.example.ui.theme.SonicEmerald
import com.example.ui.theme.SonicGold
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

private enum class TaskFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    COMPLETED("Done")
}

@Composable
fun TasksScreen(
    tasksState: UiState<List<TaskItem>>,
    bottomPaddingDp: Dp,
    onAddTask: (title: String, description: String, priority: TaskPriority, onDone: () -> Unit) -> Unit,
    onToggleTask: (TaskItem) -> Unit,
    onUpdateTask: (taskId: String, title: String, description: String, priority: TaskPriority, onDone: () -> Unit) -> Unit,
    onDeleteTask: (String) -> Unit
) {
    var activeFilter by remember { mutableStateOf(TaskFilter.ALL) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskItem?>(null) }
    var pendingDeleteTask by remember { mutableStateOf<TaskItem?>(null) }

    val allTasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val completedCount = remember(allTasks) { allTasks.count { it.completed } }
    val activeCount = allTasks.size - completedCount
    val filteredTasks = remember(allTasks, activeFilter) {
        when (activeFilter) {
            TaskFilter.ALL -> allTasks
            TaskFilter.ACTIVE -> allTasks.filter { !it.completed }
            TaskFilter.COMPLETED -> allTasks.filter { it.completed }
        }
    }
    val progressTarget = if (allTasks.isEmpty()) 0f else completedCount.toFloat() / allTasks.size.toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tasks_progress"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = bottomPaddingDp + 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "tasks_header") {
                TasksSummaryHeader(
                    totalCount = allTasks.size,
                    activeCount = activeCount,
                    completedCount = completedCount,
                    progress = animatedProgress
                )
            }

            item(key = "tasks_filters") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TaskFilter.entries.forEach { filter ->
                        val selected = activeFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { activeFilter = filter },
                            label = {
                                Text(
                                    text = when (filter) {
                                        TaskFilter.ALL -> "${filter.label} (${allTasks.size})"
                                        TaskFilter.ACTIVE -> "${filter.label} ($activeCount)"
                                        TaskFilter.COMPLETED -> "${filter.label} ($completedCount)"
                                    },
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SonicEmerald.copy(alpha = 0.2f),
                                selectedLabelColor = SonicEmerald,
                                containerColor = MidnightSurface,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = SubtleBorder,
                                selectedBorderColor = SonicEmerald.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier.testTag("tasks_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            when (tasksState) {
                is UiState.Loading -> {
                    item(key = "tasks_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 56.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = SonicEmerald)
                        }
                    }
                }

                is UiState.Error -> {
                    item(key = "tasks_error") {
                        Surface(
                            color = ElevatedCard,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, SonicCoral.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = "Tasks load error",
                                    tint = SonicCoral,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = tasksState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                is UiState.Success -> {
                    if (filteredTasks.isEmpty()) {
                        item(key = "tasks_empty") {
                            EmptyTasksCard(
                                filter = activeFilter,
                                onAddClick = { showCreateDialog = true }
                            )
                        }
                    } else {
                        items(
                            items = filteredTasks,
                            key = { it.id.ifBlank { "${it.title}_${it.createdAt?.nanoseconds}" } }
                        ) { task ->
                            TaskRowCard(
                                task = task,
                                onToggle = { onToggleTask(task) },
                                onEdit = { editingTask = task },
                                onDelete = { pendingDeleteTask = task },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateDialog = true },
            containerColor = SonicEmerald,
            contentColor = OnEmerald,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = bottomPaddingDp + 16.dp)
                .testTag("add_task_fab")
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Add new task",
                modifier = Modifier.size(26.dp)
            )
        }
    }

    if (showCreateDialog) {
        TaskEditorDialog(
            dialogTitle = "New Task",
            initialTitle = "",
            initialDescription = "",
            initialPriority = TaskPriority.MEDIUM,
            confirmLabel = "Add Task",
            onDismiss = { showCreateDialog = false },
            onConfirm = { title, desc, prio ->
                onAddTask(title, desc, prio) { showCreateDialog = false }
            }
        )
    }

    editingTask?.let { task ->
        TaskEditorDialog(
            dialogTitle = "Edit Task",
            initialTitle = task.title,
            initialDescription = task.description,
            initialPriority = task.taskPriority,
            confirmLabel = "Save",
            onDismiss = { editingTask = null },
            onConfirm = { title, desc, prio ->
                onUpdateTask(task.id, title, desc, prio) { editingTask = null }
            }
        )
    }

    pendingDeleteTask?.let { task ->
        AlertDialog(
            onDismissRequest = { pendingDeleteTask = null },
            containerColor = ElevatedCard,
            title = { Text("Delete task?") },
            text = {
                Text(
                    text = "Remove \"${task.title}\" from your personal task list?",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTask(task.id)
                        pendingDeleteTask = null
                    },
                    modifier = Modifier.testTag("confirm_delete_task_button")
                ) {
                    Text("Delete", color = SonicCoral)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTask = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun TasksSummaryHeader(
    totalCount: Int,
    activeCount: Int,
    completedCount: Int,
    progress: Float
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(
                            SonicEmerald.copy(alpha = 0.14f),
                            ElevatedCard,
                            SonicCyan.copy(alpha = 0.08f)
                        )
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Personal Tasks",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Private to your Google account • Synced live",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = SonicEmerald.copy(alpha = 0.18f),
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.TaskAlt,
                            contentDescription = "Tasks overview",
                            tint = SonicEmerald,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatPill(label = "Total", value = totalCount.toString(), accent = SonicCyan, modifier = Modifier.weight(1f))
                StatPill(label = "Active", value = activeCount.toString(), accent = SonicGold, modifier = Modifier.weight(1f))
                StatPill(label = "Done", value = completedCount.toString(), accent = SonicEmerald, modifier = Modifier.weight(1f))
            }

            LinearProgressIndicator(
                progress = { progress },
                color = SonicEmerald,
                trackColor = GlassCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
        }
    }
}

@Composable
private fun StatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MidnightSurface.copy(alpha = 0.85f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun TaskRowCard(
    task: TaskItem,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val priorityColor = when (task.taskPriority) {
        TaskPriority.HIGH -> SonicCoral
        TaskPriority.MEDIUM -> SonicGold
        TaskPriority.LOW -> SonicCyan
    }
    val cardBorder by animateColorAsState(
        targetValue = if (task.completed) SonicEmerald.copy(alpha = 0.35f) else SubtleBorder,
        label = "task_card_border"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (task.completed) MidnightSurface else ElevatedCard,
        border = BorderStroke(1.dp, cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("task_item_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggle,
                modifier = Modifier.testTag("toggle_task_button")
            ) {
                Icon(
                    imageVector = if (task.completed) Icons.Rounded.CheckCircle else Icons.Outlined.Circle,
                    contentDescription = if (task.completed) "Mark task incomplete" else "Mark task completed",
                    tint = if (task.completed) SonicEmerald else TextSecondary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (task.completed) TextTertiary else MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = priorityColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = task.taskPriority.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = priorityColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                AnimatedVisibility(visible = task.description.isNotBlank()) {
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (task.completed) TextTertiary else TextSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("edit_task_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Edit task",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_task_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "Delete task",
                    tint = SonicCoral.copy(alpha = 0.85f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyTasksCard(
    filter: TaskFilter,
    onAddClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 40.dp, horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = "No tasks",
                tint = SonicEmerald.copy(alpha = 0.7f),
                modifier = Modifier.size(48.dp)
            )
            Text(
                text = when (filter) {
                    TaskFilter.ALL -> "No tasks yet"
                    TaskFilter.ACTIVE -> "All caught up"
                    TaskFilter.COMPLETED -> "No completed tasks yet"
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = when (filter) {
                    TaskFilter.ALL -> "Tap Add Task to create your first private to-do item."
                    TaskFilter.ACTIVE -> "Everything on your list is checked off."
                    TaskFilter.COMPLETED -> "Complete a task to see it appear here."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            if (filter == TaskFilter.ALL) {
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onAddClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SonicEmerald,
                        contentColor = OnEmerald
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("empty_add_task_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Task")
                }
            }
        }
    }
}

@Composable
private fun TaskEditorDialog(
    dialogTitle: String,
    initialTitle: String,
    initialDescription: String,
    initialPriority: TaskPriority,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (title: String, description: String, priority: TaskPriority) -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    var description by remember { mutableStateOf(initialDescription) }
    var priority by remember { mutableStateOf(initialPriority) }
    var titleError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCard,
        title = { Text(dialogTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        if (it.length <= 140) {
                            title = it
                            titleError = null
                        }
                    },
                    label = { Text("Task title") },
                    isError = titleError != null,
                    supportingText = titleError?.let { msg -> { Text(msg, color = SonicCoral) } },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SonicEmerald,
                        focusedLabelColor = SonicEmerald,
                        cursorColor = SonicEmerald,
                        unfocusedBorderColor = SubtleBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 500) description = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SonicEmerald,
                        focusedLabelColor = SonicEmerald,
                        cursorColor = SonicEmerald,
                        unfocusedBorderColor = SubtleBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_description_input")
                )
                Text(
                    text = "Priority",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskPriority.entries.forEach { p ->
                        val selected = priority == p
                        val chipColor = when (p) {
                            TaskPriority.HIGH -> SonicCoral
                            TaskPriority.MEDIUM -> SonicGold
                            TaskPriority.LOW -> SonicCyan
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { priority = p },
                            label = { Text(p.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = chipColor.copy(alpha = 0.22f),
                                selectedLabelColor = chipColor,
                                containerColor = MidnightSurface,
                                labelColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("task_priority_${p.key}")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = title.trim()
                    if (trimmed.isEmpty()) {
                        titleError = "Title is required"
                    } else {
                        onConfirm(trimmed, description.trim(), priority)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = SonicEmerald,
                    contentColor = OnEmerald
                ),
                modifier = Modifier.testTag("save_task_button")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
