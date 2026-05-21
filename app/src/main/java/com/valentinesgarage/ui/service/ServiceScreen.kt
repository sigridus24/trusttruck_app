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
import com.valentinesgarage.ui.theme.NavyPale
import com.valentinesgarage.ui.theme.OrangePale
import com.valentinesgarage.ui.theme.SuccessPale
import com.valentinesgarage.ui.theme.WarmPearl
import com.valentinesgarage.ui.viewmodel.AuthViewModel
import com.valentinesgarage.ui.viewmodel.TruckViewModel
import com.valentinesgarage.util.Resource
import com.valentinesgarage.util.shimmerEffect
import com.valentinesgarage.util.bouncingClickable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.combine

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceScreen(
    checkInId: String,
    truckPlate: String,
    truckViewModel: TruckViewModel,
    authViewModel: AuthViewModel,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val tasks by remember(checkInId) {
        truckViewModel.getTasksForCheckIn(checkInId)
    }.collectAsStateWithLifecycle(emptyList())
    val singleCheckInRes by truckViewModel.singleCheckIn.collectAsStateWithLifecycle()
    val user by authViewModel.currentUser.collectAsStateWithLifecycle()
    val addTaskState by truckViewModel.addTaskState.collectAsStateWithLifecycle()

    val checkInRes by remember(checkInId, truckViewModel) {
        combine(
            truckViewModel.checkIns,
            truckViewModel.singleCheckIn
        ) { listRes, singleRes ->
            if (singleRes is Resource.Success && singleRes.data.id == checkInId) {
                Resource.Success(singleRes.data)
            } else if (listRes is Resource.Success) {
                val found = listRes.data.find { it.id == checkInId }
                if (found != null) {
                    Resource.Success(found)
                } else {
                    if (singleRes is Resource.Error) Resource.Error(singleRes.message)
                    else Resource.Loading
                }
            } else {
                if (singleRes is Resource.Error) Resource.Error(singleRes.message)
                else Resource.Loading
            }
        }
    }.collectAsStateWithLifecycle(Resource.Loading)
    val checkIn = (checkInRes as? Resource.Success)?.data
    val isCheckedOut = remember(checkIn?.status) { checkIn?.status == "CHECKED_OUT" }
    val showStatusButtons = checkIn != null && !isCheckedOut

    val fabPaddingBottom by animateDpAsState(
        targetValue = if (showStatusButtons) 88.dp + contentPadding.calculateBottomPadding() else 24.dp + contentPadding.calculateBottomPadding(),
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

    // Dynamic gradient background based on status
    val status = checkIn?.status ?: "PENDING"
    val targetBgColor1 = when (status) {
        "PENDING" -> OrangePale.copy(alpha = 0.45f)
        "IN_PROGRESS", "AWAITING_PARTS" -> NavyPale.copy(alpha = 0.35f)
        "COMPLETE" -> SuccessPale.copy(alpha = 0.45f)
        "CHECKED_OUT" -> Color(0xFFE0E0E0).copy(alpha = 0.25f)
        else -> WarmPearl
    }
    val targetBgColor2 = when (status) {
        "PENDING", "IN_PROGRESS", "AWAITING_PARTS", "COMPLETE" -> Color.White
        "CHECKED_OUT" -> WarmPearl
        else -> Color.White
    }

    val bgColor1 by animateColorAsState(
        targetValue = targetBgColor1,
        animationSpec = tween(1000, easing = LinearOutSlowInEasing),
        label = "bg_color_1"
    )
    val bgColor2 by animateColorAsState(
        targetValue = targetBgColor2,
        animationSpec = tween(1000, easing = LinearOutSlowInEasing),
        label = "bg_color_2"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(bgColor1, bgColor2)
                )
            )
    ) {
        Crossfade(
            targetState = checkIn,
            animationSpec = tween(400, easing = FastOutSlowInEasing),
            label = "content_crossfade"
        ) { currentCheckIn ->
            if (currentCheckIn == null) {
                if (singleCheckInRes is Resource.Error) {
                    Box(modifier = Modifier.fillMaxSize().padding(contentPadding), contentAlignment = Alignment.Center) {
                        Text(
                            text = (singleCheckInRes as Resource.Error).message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                } else {
                    Box(modifier = Modifier.padding(contentPadding)) {
                        ServiceScreenShimmer()
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = contentPadding.calculateTopPadding())
                ) {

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
                            text = "Estimated: ${currentCheckIn.estimatedTime.ifBlank { "Not specified" }}",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        )

                        // ── Condition photos ───────────────────────────────────
                        if (currentCheckIn.photoUris.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "Condition Photos (${currentCheckIn.photoUris.size})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(8.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(currentCheckIn.photoUris) { url ->
                                    AsyncImage(
                                        model = url,
                                        contentDescription = "Condition photo",
                                        modifier = Modifier
                                            .size(80.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .bouncingClickable { photoViewerUri = url },
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }
                        }
                    }

                    // ── Task list ──────────────────────────────────────────────────
                    val bottomListPadding = remember(showStatusButtons, contentPadding) {
                        (if (showStatusButtons) 88.dp else 16.dp) + contentPadding.calculateBottomPadding()
                    }
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = bottomListPadding),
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
                Box(modifier = Modifier.padding(bottom = contentPadding.calculateBottomPadding())) {
                    StatusActionButtons(
                        status = checkIn?.status ?: "",
                        onStartWork = { showStartWorkDialog = true },
                        onAwaitingParts = { showAwaitingPartsDialog = true },
                        onMarkComplete = { showCompleteDialog = true }
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (showStatusButtons) 88.dp + contentPadding.calculateBottomPadding() else 24.dp + contentPadding.calculateBottomPadding())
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

    // ── Full-screen photo viewer with Custom Spring Scale Transition ─────────
    photoViewerUri?.let { url ->
        Dialog(
            onDismissRequest = { photoViewerUri = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            var animateIn by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                animateIn = true
            }

            val scale by animateFloatAsState(
                targetValue = if (animateIn) 1f else 0.85f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                ),
                label = "photo_scale"
            )
            val alpha by animateFloatAsState(
                targetValue = if (animateIn) 1f else 0f,
                animationSpec = tween(300),
                label = "photo_alpha"
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { this.alpha = alpha }
                    .background(Color.Black.copy(alpha = 0.9f))
                    .clickable { photoViewerUri = null },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = url,
                    contentDescription = "Full-screen condition photo",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(RoundedCornerShape(12.dp)),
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
        modifier = modifier
            .fillMaxWidth()
            .bouncingClickable(enabled = !isReadOnly) { onToggle() },
        colors = CardDefaults.cardColors(containerColor = cardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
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

@Composable
fun ServiceScreenShimmer() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Progress header placeholder
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(150.dp)
                    .height(20.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .shimmerEffect()
            )
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(20.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .shimmerEffect()
            )
        }
        
        // Progress bar placeholder
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .shimmerEffect()
        )
        
        // Estimated time placeholder
        Box(
            modifier = Modifier
                .width(120.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(4.dp))
                .shimmerEffect()
        )
        
        Spacer(Modifier.height(8.dp))
        
        // Photo section placeholder
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .width(140.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .shimmerEffect()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .shimmerEffect()
                    )
                }
            }
        }
        
        Spacer(Modifier.height(8.dp))
        
        // Task list placeholders
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(3) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Checkbox placeholder
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .shimmerEffect()
                            )
                            // Task description placeholder
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(20.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .shimmerEffect()
                            )
                        }
                        // Note text field placeholder
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .shimmerEffect()
                        )
                    }
                }
            }
        }
    }
}
