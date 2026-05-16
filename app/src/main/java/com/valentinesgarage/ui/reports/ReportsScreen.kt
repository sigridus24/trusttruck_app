package com.valentinesgarage.ui.reports

import android.app.DatePickerDialog
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.Timestamp
import com.valentinesgarage.data.model.FilterParams
import com.valentinesgarage.ui.components.EmptyState
import com.valentinesgarage.ui.dashboard.CheckInCard
import androidx.compose.material.icons.filled.Assignment
import com.valentinesgarage.ui.viewmodel.TruckViewModel
import com.valentinesgarage.util.Resource
import java.text.SimpleDateFormat
import java.util.*

/**
 * Reports screen allowing Valentine (Admin) to filter check-in records by plate,
 * date range, and mechanic. Dates are selected via [DatePickerDialog] rather than
 * manual text entry (U4). The [Icons.AutoMirrored.Filled.ArrowBack] icon is used
 * instead of the deprecated [Icons.Default.ArrowBack] (C5).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    truckViewModel: TruckViewModel,
    innerPadding: PaddingValues = PaddingValues(0.dp)
) {
    val context = LocalContext.current
    val sdf = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    var plateSearch      by remember { mutableStateOf("") }
    var startDate        by remember { mutableStateOf<Date?>(null) }
    var endDate          by remember { mutableStateOf<Date?>(null) }
    var dateError        by remember { mutableStateOf<String?>(null) }
    var mechanicExpanded by remember { mutableStateOf(false) }
    var selectedMechanic by remember { mutableStateOf<com.valentinesgarage.data.model.User?>(null) }

    val filteredState by truckViewModel.filteredCheckIns.observeAsState()
    val mechanicsState by truckViewModel.mechanics.observeAsState()

    var showBottomSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Load all data on first composition
    LaunchedEffect(Unit) {
        truckViewModel.applyFilters(FilterParams())
        truckViewModel.loadMechanics()
    }

    // ── Date picker helpers ───────────────────────────────────────────────────
    fun showDatePicker(initial: Date?, onPicked: (Date) -> Unit) {
        val cal = Calendar.getInstance().apply { if (initial != null) time = initial }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                Calendar.getInstance().apply {
                    set(year, month, day, 0, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                    onPicked(time)
                }
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Scaffold(
        modifier = Modifier.padding(innerPadding).fillMaxSize()
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {

            // ── Filter card ───────────────────────────────────────────────────
            // Filter Trigger Button
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Reports",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                FilledTonalButton(onClick = { showBottomSheet = true }) {
                    Icon(Icons.Default.Search, contentDescription = "Filter", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Filter")
                }
            }

            if (showBottomSheet) {
                ModalBottomSheet(
                    onDismissRequest = { showBottomSheet = false },
                    sheetState = sheetState,
                    containerColor = Color.White
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp).padding(bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "Filter Reports",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 18.sp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = plateSearch,
                                onValueChange = { plateSearch = it.uppercase() },
                                label = { Text("Plate") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp)
                            )
                            OutlinedButton(
                                onClick = { showDatePicker(startDate) { startDate = it; dateError = null } },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text(if (startDate != null) sdf.format(startDate!!) else "From", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { showDatePicker(endDate) { endDate = it; dateError = null } },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text(if (endDate != null) sdf.format(endDate!!) else "To", fontSize = 12.sp)
                            }
                        }

                        if (dateError != null) {
                            Text(dateError!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                        }

                        val mechanics = if (mechanicsState is Resource.Success)
                            (mechanicsState as Resource.Success).data else emptyList()

                        androidx.compose.foundation.lazy.LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            item {
                                FilterChip(
                                    selected = selectedMechanic == null,
                                    onClick = { selectedMechanic = null },
                                    label = { Text("All", fontSize = 12.sp) }
                                )
                            }
                            items(mechanics) { mech ->
                                FilterChip(
                                    selected = selectedMechanic == mech,
                                    onClick = { selectedMechanic = mech },
                                    label = { Text(mech.name, fontSize = 12.sp) }
                                )
                            }
                        }

                        // Summary / Mini Visualization
                        if (filteredState is Resource.Success) {
                            val data = (filteredState as Resource.Success).data
                            val completedCount = data.count { it.status == "COMPLETE" || it.status == "CHECKED_OUT" }
                            val totalCount = data.size
                            val progress = if (totalCount > 0) completedCount.toFloat() / totalCount else 0f
                            
                            val animatedProgress by animateFloatAsState(
                                targetValue = progress,
                                animationSpec = ProgressIndicatorDefaults.ProgressAnimationSpec,
                                label = "progress"
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Completion: $completedCount/$totalCount", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                                LinearProgressIndicator(
                                    progress = { animatedProgress },
                                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp).height(8.dp),
                                    color = MaterialTheme.colorScheme.secondary,
                                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                    strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                                )
                                Text("${(progress * 100).toInt()}%", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    plateSearch = ""
                                    selectedMechanic = null
                                    startDate = null
                                    endDate = null
                                    dateError = null
                                    truckViewModel.clearFilters()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Clear")
                            }
                            Button(
                                onClick = {
                                    if (startDate != null && endDate != null && startDate!!.after(endDate)) {
                                        dateError = "Invalid date range"
                                        return@Button
                                    }
                                    val endCal = endDate?.let { d ->
                                        Calendar.getInstance().apply {
                                            time = d
                                            set(Calendar.HOUR_OF_DAY, 23)
                                            set(Calendar.MINUTE, 59)
                                            set(Calendar.SECOND, 59)
                                        }.time
                                    }
                                    val params = FilterParams(
                                        plate = plateSearch.ifBlank { null },
                                        employeeId = selectedMechanic?.uid,
                                        startDate = startDate?.let { Timestamp(it) },
                                        endDate = endCal?.let { Timestamp(it) }
                                    )
                                    truckViewModel.applyFilters(params)
                                    showBottomSheet = false
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                            ) {
                                Text("Apply", color = Color.White)
                            }
                        }
                    }
                }
            }

            // ── Results 
            Box(modifier = Modifier.weight(1f)) {
                when (val state = filteredState) {
                    is Resource.Loading -> CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center)
                    )
                    is Resource.Error -> Text(
                        text = state.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.Center).padding(16.dp)
                    )
                    is Resource.Success -> {
                        if (state.data.isEmpty()) {
                            EmptyState(
                                message = "No records match the applied filters",
                                icon = Icons.Default.Assignment
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(
                                    items = state.data,
                                    key = { it.id }
                                ) { item ->
                                    Box(modifier = Modifier.animateItem()) {
                                        CheckInCard(
                                            item = item,
                                            isAdmin = false,
                                            onClick = { _, _ -> },
                                            onCheckOutClick = { _ -> }
                                        )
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
}
