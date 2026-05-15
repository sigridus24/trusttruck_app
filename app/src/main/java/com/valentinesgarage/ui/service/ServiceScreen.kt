package com.valentinesgarage.ui.service

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.valentinesgarage.data.model.ServiceTask
import com.valentinesgarage.ui.theme.OrangePale
import com.valentinesgarage.ui.viewmodel.AuthViewModel
import com.valentinesgarage.ui.viewmodel.TruckViewModel
import com.valentinesgarage.util.Resource
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceScreen(
    checkInId: String,
    truckPlate: String,
    truckViewModel: TruckViewModel,
    authViewModel: AuthViewModel
) {
    val tasks by truckViewModel.getTasksForCheckIn(checkInId).collectAsStateWithLifecycle(emptyList())
    val singleCheckInRes by truckViewModel.singleCheckIn.collectAsStateWithLifecycle()
    val user by authViewModel.currentUser.collectAsStateWithLifecycle()
    val addTaskState by truckViewModel.addTaskState.collectAsStateWithLifecycle()

    var showStartWorkDialog    by remember { mutableStateOf(false) }
    var showAwaitingPartsDialog by remember { mutableStateOf(false) }
    var showCompleteDialog     by remember { mutableStateOf(false) }
    var showAddTaskDialog      by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(checkInId) {
        truckViewModel.getCheckInById(checkInId)
    }

    LaunchedEffect(addTaskState) {
        if (addTaskState is Resource.Success) {
            scope.launch { snackbarHostState.showSnackbar("Custom task added") }
        } else if (addTaskState is Resource.Error) {
            scope.launch { snackbarHostState.showSnackbar("Failed to add task") }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (singleCheckInRes is Resource.Loading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.secondary)
            }

            Column(modifier = Modifier.padding(16.dp)) {
                val done = tasks.count { it.isCompleted }
                val total = tasks.size
                val percentage = if (total > 0) done.toFloat() / total.toFloat() else 0f

                Text(
                    text = "Progress: $done / $total tasks done",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )

                LinearProgressIndicator(
                    progress = { percentage },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .height(12.dp),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = OrangePale,
                    strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                )

                if (singleCheckInRes is Resource.Success) {
                    val truck = (singleCheckInRes as Resource.Success).data
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Estimated Time: ${truck.estimatedTime}",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = tasks,
                    key = { it.id },
                    contentType = { "service_task_card" }
                ) { task ->
                    @OptIn(ExperimentalFoundationApi::class)
                    TaskCard(
                        modifier = Modifier.animateItemPlacement(),
                        task = task,
                        onToggle = {
                            val updated = task.copy(
                                isCompleted = !task.isCompleted,
                                completedBy = user?.uid ?: "",
                                completedByName = user?.name ?: "Unknown"
                            )
                            truckViewModel.updateTask(updated)
                        },
                        onSaveNote = { note ->
                            val updated = task.copy(notes = note)
                            truckViewModel.updateTask(updated)
                        }
                    )
                }
            }

            if (singleCheckInRes is Resource.Success) {
                val status = (singleCheckInRes as Resource.Success).data.status
                StatusActionButtons(
                    status = status,
                    onStartWork = { showStartWorkDialog = true },
                    onAwaitingParts = { showAwaitingPartsDialog = true },
                    onMarkComplete = { showCompleteDialog = true }
                )
            }
        }

        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))

        FloatingActionButton(
            onClick = { showAddTaskDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp),
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = Color.White
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add custom task")
        }
    }

    if (showAddTaskDialog) {
        AddCustomTaskDialog(
            onConfirm = { taskName ->
                truckViewModel.addCustomTask(checkInId, taskName)
                showAddTaskDialog = false
            },
            onDismiss = { showAddTaskDialog = false }
        )
    }

    if (showStartWorkDialog) {
        AlertDialog(
            onDismissRequest = { showStartWorkDialog = false },
            title = { Text("Start Work") },
            text = { Text("Are you sure you want to start work on this vehicle?") },
            confirmButton = {
                TextButton(onClick = {
                    truckViewModel.updateStatus(checkInId, "IN_PROGRESS")
                    showStartWorkDialog = false
                }) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { showStartWorkDialog = false }) { Text("Cancel") }
            }
        )
    }
    if (showAwaitingPartsDialog) {
        AlertDialog(
            onDismissRequest = { showAwaitingPartsDialog = false },
            title = { Text("Awaiting Parts") },
            text = { Text("Mark this vehicle as awaiting parts?") },
            confirmButton = {
                TextButton(onClick = {
                    truckViewModel.updateStatus(checkInId, "AWAITING_PARTS")
                    showAwaitingPartsDialog = false
                }) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { showAwaitingPartsDialog = false }) { Text("Cancel") }
            }
        )
    }
    if (showCompleteDialog) {
        AlertDialog(
            onDismissRequest = { showCompleteDialog = false },
            title = { Text("Mark Complete") },
            text = { Text("Are you sure all tasks are completed?") },
            confirmButton = {
                TextButton(onClick = {
                    truckViewModel.updateStatus(checkInId, "COMPLETE")
                    showCompleteDialog = false
                }) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { showCompleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun AddCustomTaskDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var taskName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Custom Task") },
        text = {
            OutlinedTextField(
                value = taskName,
                onValueChange = { taskName = it },
                label = { Text("Task description") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(
                onClick = { if (taskName.isNotBlank()) onConfirm(taskName) },
                enabled = taskName.isNotBlank()
            ) { Text("Add") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun TaskCard(
    modifier: Modifier = Modifier,
    task: ServiceTask,
    onToggle: () -> Unit,
    onSaveNote: (String) -> Unit
) {
    var note by remember(task.notes) { mutableStateOf(task.notes) }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = task.isCompleted,
                    onCheckedChange = { onToggle() },
                    colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.secondary)
                )
                Text(
                    text = task.taskName,
                    modifier = Modifier.padding(start = 8.dp),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (task.isCompleted) {
                Text(
                    text = "Done by: ${task.completedByName}",
                    fontSize = 12.sp,
                    color = Color(0xFF4CAF50),
                    modifier = Modifier.padding(start = 48.dp),
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Add note...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                minLines = 2,
                trailingIcon = {
                    TextButton(onClick = { onSaveNote(note) }) {
                        Text("SAVE", color = MaterialTheme.colorScheme.secondary)
                    }
                }
            )
        }
    }
}

@Composable
fun StatusActionButtons(
    status: String,
    onStartWork: () -> Unit,
    onAwaitingParts: () -> Unit,
    onMarkComplete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (status == "PENDING") {
            Button(
                onClick = onStartWork,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
            ) {
                Text("START WORK", color = Color.White)
            }
        }

        if (status == "IN_PROGRESS") {
            OutlinedButton(
                onClick = onAwaitingParts,
                modifier = Modifier.padding(end = 8.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
            ) {
                Text("AWAITING PARTS", color = MaterialTheme.colorScheme.primary)
            }
        }

        if (status == "IN_PROGRESS" || status == "AWAITING_PARTS") {
            Button(
                onClick = onMarkComplete,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
            ) {
                Text("MARK COMPLETE", color = Color.White)
            }
        }
    }
}
