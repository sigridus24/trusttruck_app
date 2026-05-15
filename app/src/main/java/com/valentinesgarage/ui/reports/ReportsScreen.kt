package com.valentinesgarage.ui.reports

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.AutoMirrored.Filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.Timestamp
import com.valentinesgarage.data.model.FilterParams
import com.valentinesgarage.ui.dashboard.CheckInCard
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
    onNavigateBack: () -> Unit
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
        topBar = {
            TopAppBar(
                title = { Text("Reports", color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        // C5 fix: AutoMirrored replaces deprecated Icons.Default.ArrowBack
                        Icon(ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {

            // ── Filter card ───────────────────────────────────────────────────
            Card(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Filter Reports",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // Plate filter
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

                    // Date range — DatePickerDialog buttons (U4)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showDatePicker(startDate) { startDate = it; dateError = null } },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Default.DateRange,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (startDate != null) sdf.format(startDate!!) else "From date",
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = { showDatePicker(endDate) { endDate = it; dateError = null } },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Default.DateRange,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (endDate != null) sdf.format(endDate!!) else "To date",
                                maxLines = 1
                            )
                        }
                    }
                    if (startDate != null || endDate != null) {
                        TextButton(onClick = { startDate = null; endDate = null }) {
                            Text("Clear dates", color = MaterialTheme.colorScheme.error)
                        }
                    }

                    // Mechanic dropdown (F3 — replaces raw UID text field)
                    val mechanics = if (mechanicsState is Resource.Success)
                        (mechanicsState as Resource.Success).data else emptyList()

                    ExposedDropdownMenuBox(
                        expanded = mechanicExpanded,
                        onExpandedChange = { mechanicExpanded = !mechanicExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedMechanic?.name ?: "All mechanics",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Filter by Mechanic") },
                            modifier = Modifier.fillMaxWidth().menuAnchor(),
                            trailingIcon = {
                                Row {
                                    if (selectedMechanic != null) {
                                        IconButton(onClick = { selectedMechanic = null }) {
                                            Icon(Icons.Default.Clear, contentDescription = "Clear mechanic")
                                        }
                                    }
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = mechanicExpanded)
                                }
                            }
                        )
                        ExposedDropdownMenu(
                            expanded = mechanicExpanded,
                            onDismissRequest = { mechanicExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("All mechanics") },
                                onClick = { selectedMechanic = null; mechanicExpanded = false }
                            )
                            mechanics.forEach { mech ->
                                DropdownMenuItem(
                                    text = { Text(mech.name) },
                                    onClick = { selectedMechanic = mech; mechanicExpanded = false }
                                )
                            }
                        }
                    }

                    if (dateError != null) {
                        Text(dateError!!, color = MaterialTheme.colorScheme.error)
                    }

                    // Action buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                plateSearch      = ""
                                selectedMechanic = null
                                startDate        = null
                                endDate          = null
                                dateError        = null
                                truckViewModel.clearFilters()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Clear")
                        }
                        Button(
                            onClick = {
                                // Validate date range order
                                if (startDate != null && endDate != null && startDate!!.after(endDate)) {
                                    dateError = "\"From\" date must be before \"To\" date"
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
                                    plate      = plateSearch.ifBlank { null },
                                    employeeId = selectedMechanic?.uid,
                                    startDate  = startDate?.let { Timestamp(it) },
                                    endDate    = endCal?.let { Timestamp(it) }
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
