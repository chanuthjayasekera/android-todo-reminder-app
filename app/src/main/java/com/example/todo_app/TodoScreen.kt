package com.example.todo_app

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.util.Calendar

private enum class Filter { ALL, ACTIVE, DONE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoScreen(
    storage: TodoStorage,
    soundFx: SoundFx
){
    val context = LocalContext.current

    var items by remember { mutableStateOf<List<TodoItem>>(emptyList()) }
    var filter by remember { mutableStateOf(Filter.ALL) }

    var addOpen by remember { mutableStateOf(false) }
    var newText by remember { mutableStateOf("") }
    var newDueAt by remember { mutableStateOf<Long?>(null) }

    var editOpen by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<TodoItem?>(null) }
    var editText by remember { mutableStateOf("") }
    var editDueAt by remember { mutableStateOf<Long?>(null) }

    // live clock
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000)
        }
    }

    // initial load
    LaunchedEffect(Unit) {
        items = storage.load().sortedByDescending { it.createdAt }
    }

    // auto-save whenever list changes
    LaunchedEffect(items) {
        storage.save(items)
    }

    // Release sound pool
    DisposableEffect(Unit) {
        onDispose { soundFx.release() }
    }

    val stats = remember(items) {
        val done = items.count { it.isDone }
        val total = items.size
        done to total
    }

    val visibleItems = remember(items, filter) {
        when(filter){
            Filter.ALL -> items
            Filter.ACTIVE -> items.filter { !it.isDone }
            Filter.DONE -> items.filter { it.isDone }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("To-Do")
                        Text(
                            text = "${stats.first}/${stats.second} completed • ${formatClock(nowMillis)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        if (items.isNotEmpty()) {
                            val hasActive = items.any { !it.isDone }
                            items = if (hasActive) {
                                soundFx.playComplete()
                                items.map { it.copy(isDone = true) }
                            } else items
                        }
                    }) {
                        Icon(Icons.Default.DoneAll, contentDescription = "Mark all done")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { addOpen = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {

            FilterRow(
                filter = filter,
                onChange = { filter = it },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(12.dp))

            AnimatedVisibility(visibleItems.isEmpty()) {
                EmptyState(
                    filter = filter,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp)
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(visibleItems, key = { it.id }) { item ->
                    TodoCard(
                        item = item,
                        onToggleDone = {
                            // optional: when marking done, cancel alarm
                            val next = item.copy(isDone = !item.isDone)
                            items = items.map { if (it.id == item.id) next else it }

                            if (next.isDone) {
                                AlarmScheduler.cancel(context, next)
                                soundFx.playComplete()
                            } else {
                                // if turning back to active and still has a future due time, re-schedule
                                val due = next.dueAtMillis
                                if (due != null && due > System.currentTimeMillis()) {
                                    AlarmScheduler.schedule(context, next)
                                }
                            }
                        },
                        onEdit = {
                            editingItem = item
                            editText = item.text
                            editDueAt = item.dueAtMillis
                            editOpen = true
                        },
                        onDelete = {
                            AlarmScheduler.cancel(context, item)
                            items = items.filterNot { it.id == item.id }
                            soundFx.playDelete()
                        }
                    )
                }
            }
        }
    }

    if (addOpen) {
        AddTaskDialog(
            text = newText,
            dueAtMillis = newDueAt,
            onPickTime = { newDueAt = it },
            onClearTime = { newDueAt = null },
            onTextChange = { newText = it },
            onDismiss = {
                addOpen = false
                newText = ""
                newDueAt = null
            },
            onAdd = {
                val t = newText.trim()
                if (t.isNotEmpty()) {
                    val created = TodoItem(text = t, dueAtMillis = newDueAt)
                    items = listOf(created) + items

                    val due = created.dueAtMillis
                    if (due != null && due > System.currentTimeMillis() && !created.isDone) {
                        AlarmScheduler.schedule(context, created)
                    }
                }

                addOpen = false
                newText = ""
                newDueAt = null
            }
        )
    }

    if (editOpen && editingItem != null) {
        EditTaskDialog(
            text = editText,
            dueAtMillis = editDueAt,
            onPickTime = { editDueAt = it },
            onClearTime = { editDueAt = null },
            onTextChange = { editText = it },
            onDismiss = {
                editOpen = false
                editingItem = null
                editText = ""
                editDueAt = null
            },
            onSave = {
                val updated = editText.trim()
                val target = editingItem

                if (target != null && updated.isNotEmpty()) {

                    // ✅ IMPORTANT FIX:
                    // always cancel the OLD alarm first (same id requestCode)
                    AlarmScheduler.cancel(context, target)

                    val updatedItem = target.copy(
                        text = updated,
                        dueAtMillis = editDueAt
                    )

                    items = items.map { if (it.id == target.id) updatedItem else it }

                    // ✅ IMPORTANT FIX:
                    // schedule the NEW alarm using updatedItem
                    val due = updatedItem.dueAtMillis
                    if (due != null && due > System.currentTimeMillis() && !updatedItem.isDone) {
                        AlarmScheduler.schedule(context, updatedItem)
                    }
                }

                editOpen = false
                editingItem = null
                editText = ""
                editDueAt = null
            }
        )
    }
}

@Composable
private fun FilterRow(
    filter: Filter,
    onChange: (Filter) -> Unit,
    modifier: Modifier = Modifier
){
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AssistChip(
            onClick = { onChange(Filter.ALL) },
            label = { Text("All") },
            leadingIcon = { Icon(Icons.Default.List, contentDescription = null) },
            colors = AssistChipDefaults.assistChipColors(
                containerColor = if (filter == Filter.ALL) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface
            )
        )
        AssistChip(
            onClick = { onChange(Filter.ACTIVE) },
            label = { Text("Active") },
            leadingIcon = { Icon(Icons.Default.FilterAlt, contentDescription = null) },
            colors = AssistChipDefaults.assistChipColors(
                containerColor = if (filter == Filter.ACTIVE) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface
            )
        )
        AssistChip(
            onClick = { onChange(Filter.DONE) },
            label = { Text("Done") },
            leadingIcon = { Icon(Icons.Default.Check, contentDescription = null) },
            colors = AssistChipDefaults.assistChipColors(
                containerColor = if (filter == Filter.DONE) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface
            )
        )

        Spacer(Modifier.weight(1f))

        Text(
            text = when(filter){
                Filter.ALL -> "Showing all"
                Filter.ACTIVE -> "Showing active"
                Filter.DONE -> "Showing done"
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EmptyState(filter: Filter, modifier: Modifier = Modifier){
    Card(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.List,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Column {
                Text(
                    text = when(filter){
                        Filter.ALL -> "No tasks yet"
                        Filter.ACTIVE -> "No active tasks"
                        Filter.DONE -> "No completed tasks"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Tap + to add a new task.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TodoCard(
    item: TodoItem,
    onToggleDone: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
){
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (item.isDone) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IconButton(onClick = onToggleDone) {
                    Icon(
                        imageVector = if (item.isDone) Icons.Default.Check else Icons.Default.Clear,
                        contentDescription = if (item.isDone) "Done" else "Not done"
                    )
                }

                Text(
                    text = item.text,
                    modifier = Modifier.weight(1f),
                    maxLines = Int.MAX_VALUE,
                    overflow = TextOverflow.Clip,
                    style = MaterialTheme.typography.bodyLarge
                )

                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit")
                }

                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete")
                }
            }

            if (item.dueAtMillis != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Reminder: ${formatDateTime(item.dueAtMillis)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AddTaskDialog(
    text: String,
    dueAtMillis: Long?,
    onPickTime: (Long) -> Unit,
    onClearTime: () -> Unit,
    onTextChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onAdd: () -> Unit
){
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = onTextChange,
                    singleLine = true,
                    placeholder = { Text("e.g., Buy groceries") }
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    AssistChip(
                        onClick = { pickTimeToday(context, onPickTime) },
                        label = { Text(if (dueAtMillis == null) "Set reminder time" else formatClock(dueAtMillis)) },
                        leadingIcon = { Icon(Icons.Default.Alarm, contentDescription = null) }
                    )

                    if (dueAtMillis != null) {
                        Spacer(Modifier.width(8.dp))
                        TextButton(onClick = onClearTime) { Text("Clear") }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onAdd, enabled = text.trim().isNotEmpty()) { Text("Add") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun EditTaskDialog(
    text: String,
    dueAtMillis: Long?,
    onPickTime: (Long) -> Unit,
    onClearTime: () -> Unit,
    onTextChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
){
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = onTextChange,
                    singleLine = false,
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp),
                    placeholder = { Text("Update task text") }
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    AssistChip(
                        onClick = { pickTimeToday(context, onPickTime) },
                        label = { Text(if (dueAtMillis == null) "Set reminder time" else formatClock(dueAtMillis)) },
                        leadingIcon = { Icon(Icons.Default.Alarm, contentDescription = null) }
                    )

                    if (dueAtMillis != null) {
                        Spacer(Modifier.width(8.dp))
                        TextButton(onClick = onClearTime) { Text("Clear") }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSave, enabled = text.trim().isNotEmpty()) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

/* -------------------- Time picker -------------------- */

private fun pickTimeToday(context: Context, onPicked: (Long) -> Unit) {
    val cal = Calendar.getInstance()
    val is24 = DateFormat.is24HourFormat(context)
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    val minute = cal.get(Calendar.MINUTE)

    android.app.TimePickerDialog(
        context,
        { _, h, m ->
            val c = Calendar.getInstance()
            c.set(Calendar.SECOND, 0)
            c.set(Calendar.MILLISECOND, 0)
            c.set(Calendar.HOUR_OF_DAY, h)
            c.set(Calendar.MINUTE, m)

            if (c.timeInMillis <= System.currentTimeMillis()) {
                c.add(Calendar.DAY_OF_YEAR, 1)
            }

            onPicked(c.timeInMillis)
        },
        hour,
        minute,
        is24
    ).show()
}

/* -------------------- Format helpers -------------------- */

private fun formatClock(millis: Long): String {
    val c = Calendar.getInstance().apply { timeInMillis = millis }
    val h = c.get(Calendar.HOUR_OF_DAY)
    val m = c.get(Calendar.MINUTE)
    return "%02d:%02d".format(h, m)
}

private fun formatDateTime(millis: Long): String {
    val c = Calendar.getInstance().apply { timeInMillis = millis }
    val y = c.get(Calendar.YEAR)
    val mo = c.get(Calendar.MONTH) + 1
    val d = c.get(Calendar.DAY_OF_MONTH)
    val h = c.get(Calendar.HOUR_OF_DAY)
    val mi = c.get(Calendar.MINUTE)
    return "%04d-%02d-%02d %02d:%02d".format(y, mo, d, h, mi)
}
