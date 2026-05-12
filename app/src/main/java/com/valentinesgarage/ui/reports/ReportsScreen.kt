package com.valentinesgarage.ui.reports

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.Timestamp
import com.valentinesgarage.data.model.FilterParams
import com.valentinesgarage.ui.dashboard.CheckInCard
import com.valentinesgarage.ui.viewmodel.TruckViewModel
import com.valentinesgarage.util.Resource
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    truckViewModel: TruckViewModel,
    onNavigateBack: () -> Unit
) {
    var plateSearch   by remember { mutableStateOf("") }
    var employeeId    by remember { mutableStateOf("") }
    var startDateText by remember { mutableStateOf("") }
    var endDateText   by remember { mutableStateOf("") }
    var dateError     by remember { mutableStateOf<String?>(null) }

    val sdf = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }

    val filteredState by truckViewModel.filteredCheckIns.observeAsState()

    LaunchedEffect(Unit) {
        truckViewModel.applyFilters(FilterParams())
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reports", color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {

            Card(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Filter Reports", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

                    OutlinedTextField(
                        value = plateSearch,
                        onValueChange = { plateSearch = it.uppercase() },
                        label = { Text("License Plate") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        trailingIcon = {
                            if (plateSearch.isNotEmpty()) {
                                IconButton(onClick = { plateSearch = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear plate")
                                }
                            }
                        }
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = startDateText,
                            onValueChange = { startDateText = it; dateError = null },
                            label = { Text("From (dd/MM/yyyy)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            isError = dateError != null && startDateText.isNotEmpty()
                        )
                        OutlinedTextField(
                            value = endDateText,
                            onValueChange = { endDateText = it; dateError = null },
                            label = { Text("To (dd/MM/yyyy)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            isError = dateError != null && endDateText.isNotEmpty()
                        )
                    }

                    OutlinedTextField(
                        value = employeeId,
                        onValueChange = { employeeId = it },
                        label = { Text("Employee UID (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        trailingIcon = {
                            if (employeeId.isNotEmpty()) {
                                IconButton(onClick = { employeeId = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear employee")
                                }
                            }
                        }
                    )

                    if (dateError != null) {
                        Text(dateError!!, color = MaterialTheme.colorScheme.error)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                plateSearch   = ""
                                employeeId    = ""
                                startDateText = ""
                                endDateText   = ""
                                dateError     = null
                                truckViewModel.applyFilters(FilterParams())
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Clear")
                        }
                        Button(
                            onClick = {
                                var startTs: Timestamp? = null
                                var endTs: Timestamp? = null
                                try {
                                    if (startDateText.isNotBlank()) {
                                        sdf.isLenient = false
                                        startTs = Timestamp(sdf.parse(startDateText)!!)
                                    }
                                    if (endDateText.isNotBlank()) {
                                        sdf.isLenient = false
                                        val cal = Calendar.getInstance()
                                        cal.time = sdf.parse(endDateText)!!
                                        cal.set(Calendar.HOUR_OF_DAY, 23)
                                        cal.set(Calendar.MINUTE, 59)
                                        cal.set(Calendar.SECOND, 59)
                                        endTs = Timestamp(cal.time)
                                    }
                                    dateError = null
                                } catch (e: Exception) {
                                    dateError = "Invalid date — use dd/MM/yyyy"
                                    return@Button
                                }

                                val params = FilterParams(
                                    plate      = plateSearch.ifBlank { null },
                                    employeeId = employeeId.ifBlank { null },
                                    startDate  = startTs,
                                    endDate    = endTs
                                )
                                truckViewModel.applyFilters(params)
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                        ) {
                            Text("Apply", color = Color.White)
                        }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (val state = filteredState) {
                    is Resource.Loading -> Box(modifier = Modifier.fillMaxSize()) {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }
                    is Resource.Error   -> Text(
                        text = state.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.Center).padding(16.dp)
                    )
                    is Resource.Success -> {
                        if (state.data.isEmpty()) {
                            Text(
                                text = "No records match the applied filters",
                                modifier = Modifier.align(Alignment.Center),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(state.data) { item ->
                                    CheckInCard(
                                        item = item,
                                        isAdmin = false,
                                        onClick = {},
                                        onCheckOutClick = {}
                                    )
                                }
                            }
                        }
                    }
                    null -> {}
                }
            }
        }
    }
}
