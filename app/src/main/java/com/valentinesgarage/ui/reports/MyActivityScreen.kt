package com.valentinesgarage.ui.reports

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.valentinesgarage.ui.components.EmptyState
import com.valentinesgarage.data.model.ServiceTask
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ListAlt
import com.valentinesgarage.ui.theme.SuccessPale
import com.valentinesgarage.ui.viewmodel.AuthViewModel
import com.valentinesgarage.ui.viewmodel.TruckViewModel
import com.valentinesgarage.util.Resource
import java.text.SimpleDateFormat
import java.util.*

/**
 * Screen for mechanics to view their own completed tasks (F5).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyActivityScreen(
    truckViewModel: TruckViewModel,
    authViewModel: AuthViewModel,
    onNavigateBack: () -> Unit
) {
    val user by authViewModel.currentUser.observeAsState()
    val reportData by truckViewModel.reportData.observeAsState()
    val sdf = remember { SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()) }

    LaunchedEffect(Unit) {
        truckViewModel.loadReportData()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Activity", color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (val state = reportData) {
                is Resource.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                    }
                }
                is Resource.Error -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(state.message, color = MaterialTheme.colorScheme.error)
                    }
                }
                is Resource.Success -> {
                    val allTasks = state.data.second
                    val myTasks = allTasks.filter { 
                        it.isCompleted && (user?.role == "ADMIN" || it.completedBy == user?.uid)
                    }.sortedByDescending { it.completedAt?.toDate() }

                    if (myTasks.isEmpty()) {
                        EmptyState(
                            message = "No completed tasks found",
                            icon = Icons.Default.ListAlt
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = myTasks,
                                key = { it.id }
                            ) { task ->
                                Box(modifier = Modifier.animateItem()) {
                                    MyTaskCard(task = task, sdf = sdf)
                                }
                            }
                        }
                    }
                }
                null -> {}
            }
        }
    }
}

@Composable
fun MyTaskCard(task: ServiceTask, sdf: SimpleDateFormat) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = task.taskName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(
                    color = SuccessPale,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "DONE",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            
            if (task.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Notes: ${task.notes}",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                )
            }

            task.completedAt?.let {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Completed: ${sdf.format(it.toDate())}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                )
            }
        }
    }
}
