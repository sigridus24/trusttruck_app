package com.valentinesgarage.ui.reports

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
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
import com.valentinesgarage.ui.theme.GarageNavy
import com.valentinesgarage.ui.theme.NavyPale
import com.valentinesgarage.ui.theme.OrangePale
import com.valentinesgarage.ui.theme.SuccessPale
import com.valentinesgarage.ui.viewmodel.AuthViewModel
import com.valentinesgarage.ui.viewmodel.TruckViewModel
import com.valentinesgarage.util.Resource
import java.text.SimpleDateFormat
import java.util.*

private val employeeDateFormat = SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault())

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployeeReportScreen(
    truckViewModel: TruckViewModel,
    authViewModel: AuthViewModel,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val reportState by truckViewModel.reportData.collectAsStateWithLifecycle()
    val user by authViewModel.currentUser.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        truckViewModel.loadReportData()
        authViewModel.loadCurrentUser()
    }

    Box(modifier = Modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding())) {
        when (val state = reportState) {
            is Resource.Loading -> Box(modifier = Modifier.fillMaxSize()) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = MaterialTheme.colorScheme.secondary)
            }
            is Resource.Error -> Box(modifier = Modifier.fillMaxSize()) {
                Text(
                    state.message,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.align(Alignment.Center).padding(16.dp)
                )
            }
            is Resource.Success -> {
                val (_, tasks) = state.data
                val completedTasks = tasks.filter { it.isCompleted && it.completedByName.isNotBlank() }.let { list ->
                    if (user?.role == "ADMIN") list else list.filter { it.completedBy == user?.uid }
                }

                if (completedTasks.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Text(
                            "No completed tasks found",
                            modifier = Modifier.align(Alignment.Center),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        )
                    }
                } else {
                    val grouped: Map<String, List<ServiceTask>> = completedTasks
                        .groupBy { it.completedByName.ifBlank { it.completedBy } }
                        .toSortedMap()

                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            top = 16.dp,
                            end = 16.dp,
                            bottom = 16.dp + contentPadding.calculateBottomPadding()
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item {
                            ElevatedCard(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.elevatedCardColors(containerColor = NavyPale),
                                elevation = CardDefaults.elevatedCardElevation(2.dp),
                                shape = MaterialTheme.shapes.large
                            ) {
                                Column(modifier = Modifier.padding(20.dp)) {
                                    Text(
                                        "Active Employees: ${grouped.size}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = GarageNavy
                                    )
                                    Text(
                                        "Total Work Items: ${completedTasks.size}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = GarageNavy.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }
                        items(
                            grouped.entries.toList(),
                            key = { (name, _) -> name },
                            contentType = { "employee_task_card" }
                        ) { (employeeName, employeeTasks) ->
                            EmployeeTaskCard(
                                employeeName = employeeName,
                                tasks = employeeTasks
                            )
                        }
                    }
                }
            }
            null -> {}
        }
    }
}

@Composable
private fun EmployeeTaskCard(
    employeeName: String,
    tasks: List<ServiceTask>
) {
    var expanded by remember { mutableStateOf(false) }

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        shape = MaterialTheme.shapes.large
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .background(OrangePale)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = employeeName,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${tasks.size} task(s) completed",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            if (expanded) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    tasks.forEach { task ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = SuccessPale.copy(alpha = 0.5f),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = task.taskName,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (task.notes.isNotBlank()) {
                                    Text(
                                        text = "Notes: ${task.notes}",
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                                task.completedAt?.let {
                                    Text(
                                        text = "Time: ${employeeDateFormat.format(it.toDate())}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Light,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
