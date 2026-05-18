package com.valentinesgarage.ui.service

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.valentinesgarage.data.model.ServiceTask
import com.valentinesgarage.data.model.TruckCheckIn
import com.valentinesgarage.ui.theme.OrangePale
import com.valentinesgarage.ui.theme.SuccessPale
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

    val checkIn = (singleCheckInRes as? Resource.Success)?.data
    val isCheckedOut = remember(checkIn?.status) { checkIn?.status == "CHECKED_OUT" }
    val showStatusButtons = checkIn != null && !isCheckedOut

    val fabPaddingBottom by animateDpAsState(
        targetValue = if (showStatusButtons) 88.dp else 24.dp,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "fab_padding_bottom"
    )

    var showStartWorkDialog     by remember { mutableStateOf(false) }
    var showAwaitingPartsDialog by remember { mutableStateOf(false) }
    var showCompleteDialog      by remember { mutableStateOf(false) }
    var showAddTaskDialog       by remember { mutableStateOf(false) }

    // Photo viewer state
    var photoViewerUri by remember { mutableStateOf<String?>(null) }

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

            // Loading indicator while syncing
            AnimatedVisibility(visible = singleCheckInRes is Resource.Loading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            // ── Read-only banner ───────────────────────────────────────────
            AnimatedVisibility(
                visible = isCheckedOut,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFF1B5E20).copy(alpha = 0.1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = null,
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            "This record has been checked out and is read-only",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF2E7D32)
                        )
                    }
                }
            }

            // ── Progress bar ───────────────────────────────────────────────
            if (checkIn != null) {
                Column(modifier = Modifier.padding(16.dp)) {
                    val done  = tasks.count { it.isCompleted }
                    val total = tasks.size
                    val pct   = if (total > 0) done.toFloat() / total.toFloat() else 0f

                    val animatedPct by animateFloatAsState(
                        targetValue = pct,
                        animationSpec = remember { tween(600, easing = FastOutSlowInEasing) },
                        label = "task_progress"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Progress: $done / $total tasks",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        if (total > 0) {
                            Text(
                                text = "${(pct * 100).toInt()}%",
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { animatedPct },
                        modifier = remember { 
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .height(12.dp) 
                        },
                        color = MaterialTheme.colorScheme.secondary,
                        trackColor = OrangePale,
                        strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                    )

                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Estimated: ${checkIn.estimatedTime.ifBlank { "Not specified" }}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                    )

                    // ── Condition photos ───────────────────────────────────
                    if (checkIn.photoUris.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Condition Photos (${checkIn.photoUris.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(8.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(checkIn.photoUris) { url ->
                                AsyncImage(
                                    model = url,
                                    contentDescription = "Condition photo",
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { photoViewerUri = url },
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    }
                }
            }

            // ── Task list ──────────────────────────────────────────────────
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 80.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = tasks,
                    key = { it.id },
                    contentType = { "service_task_card" }
                ) { task ->
                    @OptIn(ExperimentalFoundationApi::class)
                    TaskCard(
                        modifier = Modifier.animateItemPlacement(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessLow
                            )
                        ),
                        task = task,
                        isReadOnly = isCheckedOut,
                        onToggle = {
                            if (!isCheckedOut) {
                                val updated = task.copy(
                                    isCompleted = !task.isCompleted,
                                    completedBy = user?.uid ?: "",
                                    completedByName = user?.name ?: "Unknown"
                                )
                                truckViewModel.updateTask(updated)
                            }
                        },
                        onSaveNote = { note ->
                            if (!isCheckedOut) {
                                val updated = task.copy(notes = note)
                                truckViewModel.updateTask(updated)
                            }
                        }
                    )
                }
            }
        }

        // ── Bottom Action Bar — Animated ───────────────────────────────
        AnimatedVisibility(
            visible = showStatusButtons,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shadowElevation = 8.dp,
                color = Color.White
            ) {
                StatusActionButtons(
                    status = checkIn?.status ?: "",
                    onStartWork = { showStartWorkDialog = true },
                    onAwaitingParts = { showAwaitingPartsDialog = true },
                    onMarkComplete = { showCompleteDialog = true }
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // FAB — hidden when checked out
        AnimatedVisibility(
            visible = !isCheckedOut,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = fabPaddingBottom, end = 24.dp),
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut()
        ) {
            FloatingActionButton(
                onClick = { showAddTaskDialog = true },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add custom task")
            }
        }
    }

    // ── Full-screen photo viewer ───────────────────────────────────────────
    photoViewerUri?.let { url ->
        Dialog(
            onDismissRequest = { photoViewerUri = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .clickable { photoViewerUri = null },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = url,
                    contentDescription = "Full-screen condition photo",
                    modifier = Modifier.fillMaxWidth(),
                    contentScale = ContentScale.Fit
                )
                IconButton(
                    onClick = { photoViewerUri = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                }
            }
        }
    }

    // ── Dialogs ────────────────────────────────────────────────────────────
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
        ConfirmDialog(
            title = "Start Work",
            body = "Are you sure you want to start work on this vehicle?",
            onConfirm = {
                truckViewModel.updateStatus(checkInId, "IN_PROGRESS")
                showStartWorkDialog = false
            },
            onDismiss = { showStartWorkDialog = false }
        )
    }

    if (showAwaitingPartsDialog) {
        ConfirmDialog(
            title = "Awaiting Parts",
            body = "Mark this vehicle as awaiting parts?",
            onConfirm = {
                truckViewModel.updateStatus(checkInId, "AWAITING_PARTS")
                showAwaitingPartsDialog = false
            },
            onDismiss = { showAwaitingPartsDialog = false }
        )
    }

    if (showCompleteDialog) {
        ConfirmDialog(
            title = "Mark Complete",
            body = "Are you sure all tasks are completed?",
            onConfirm = {
                truckViewModel.updateStatus(checkInId, "COMPLETE")
                showCompleteDialog = false
            },
            onDismiss = { showCompleteDialog = false }
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Sub-composables
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun AddCustomTaskDialog(onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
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
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ConfirmDialog(
    title: String,
    body: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Confirm") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun TaskCard(
    modifier: Modifier = Modifier,
    task: ServiceTask,
    isReadOnly: Boolean = false,
    onToggle: () -> Unit,
    onSaveNote: (String) -> Unit
) {
    var note by remember(task.notes) { mutableStateOf(task.notes) }

    val cardBg by animateColorAsState(
        targetValue = if (task.isCompleted) SuccessPale.copy(alpha = 0.5f) else Color.White,
        animationSpec = remember { tween(300) },
        label = "task_card_bg"
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = task.isCompleted,
                    onCheckedChange = { if (!isReadOnly) onToggle() },
                    enabled = !isReadOnly,
                    colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.secondary)
                )
                Text(
                    text = task.taskName,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .weight(1f),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            AnimatedVisibility(visible = task.isCompleted) {
                Text(
                    text = "✓  Done by: ${task.completedByName}",
                    fontSize = 12.sp,
                    color = Color(0xFF388E3C),
                    modifier = Modifier.padding(start = 48.dp, bottom = 4.dp),
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Note field — hidden (read-only text) when checked out
            if (isReadOnly) {
                if (task.notes.isNotBlank()) {
                    Text(
                        text = "Note: ${task.notes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                        modifier = Modifier.padding(start = 48.dp, top = 4.dp)
                    )
                }
            } else {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Add note…") },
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
}

@Composable
fun StatusActionButtons(
    status: String,
    onStartWork: () -> Unit,
    onAwaitingParts: () -> Unit,
    onMarkComplete: () -> Unit
) {
    AnimatedContent(
        targetState = status,
        transitionSpec = {
            if (targetState != "PENDING") {
                (slideInVertically { it } + fadeIn()).togetherWith(slideOutVertically { -it } + fadeOut())
            } else {
                (slideInVertically { -it } + fadeIn()).togetherWith(slideOutVertically { it } + fadeOut())
            }.using(SizeTransform(clip = false))
        },
        label = "status_buttons_transition"
    ) { currentStatus ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (currentStatus == "PENDING") {
                Button(
                    onClick = onStartWork,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) { Text("START WORK", color = Color.White) }
            } else {
                OutlinedButton(
                    onClick = onAwaitingParts,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                ) { Text("AWAITING PARTS", color = MaterialTheme.colorScheme.primary) }

                Button(
                    onClick = onMarkComplete,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) { Text("MARK COMPLETE", color = Color.White) }
            }
        }
    }
}
