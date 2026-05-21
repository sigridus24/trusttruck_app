package com.valentinesgarage.ui.reports

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.firebase.Timestamp
import com.valentinesgarage.data.model.FilterParams
import com.valentinesgarage.data.model.TruckCheckIn
import com.valentinesgarage.data.model.User
import com.valentinesgarage.ui.theme.OrangePale
import com.valentinesgarage.ui.theme.SuccessPale
import com.valentinesgarage.ui.theme.ErrorPale
import com.valentinesgarage.ui.theme.NeutralPale
import com.valentinesgarage.ui.viewmodel.TruckViewModel
import com.valentinesgarage.util.Resource
import com.valentinesgarage.util.shimmerEffect
import java.text.SimpleDateFormat
import java.util.*

private val reportCardDateFormat = SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault())

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    truckViewModel: TruckViewModel,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    var plateSearch   by remember { mutableStateOf("") }
    var startDateText by remember { mutableStateOf("") }
    var endDateText   by remember { mutableStateOf("") }
    var dateError     by remember { mutableStateOf<String?>(null) }

    var selectedMechanic  by remember { mutableStateOf<User?>(null) }
    var mechanicExpanded  by remember { mutableStateOf(false) }

    val sdf = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }

    val filteredState by truckViewModel.filteredCheckIns.collectAsStateWithLifecycle()
    val mechanicsState by truckViewModel.mechanics.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        truckViewModel.applyFilters(FilterParams())
        truckViewModel.loadMechanics()
    }

    val mechanics: List<User> = when (val ms = mechanicsState) {
        is Resource.Success -> ms.data
        else -> emptyList()
    }

    Box(modifier = Modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding())) {
        Column(modifier = Modifier.fillMaxSize()) {

            Card(
                modifier = Modifier.fillMaxWidth().padding(8.dp).animateContentSize(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Filter Reports", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)

                    OutlinedTextField(
                        value = plateSearch,
                        onValueChange = { plateSearch = it.uppercase() },
                        label = { Text("License Plate") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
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
                            shape = MaterialTheme.shapes.medium,
                            isError = dateError != null && startDateText.isNotEmpty()
                        )
                        OutlinedTextField(
                            value = endDateText,
                            onValueChange = { endDateText = it; dateError = null },
                            label = { Text("To (dd/MM/yyyy)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            isError = dateError != null && endDateText.isNotEmpty()
                        )
                    }

                    ExposedDropdownMenuBox(
                        expanded = mechanicExpanded,
                        onExpandedChange = { mechanicExpanded = !mechanicExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedMechanic?.name ?: "All Mechanics",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Filter by Mechanic") },
                            shape = MaterialTheme.shapes.medium,
                            trailingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (selectedMechanic != null) {
                                        IconButton(onClick = {
                                            selectedMechanic = null
                                            mechanicExpanded = false
                                        }) {
                                            Icon(Icons.Default.Clear, contentDescription = "Clear mechanic")
                                        }
                                    }
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = mechanicExpanded)
                                }
                            },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = mechanicExpanded,
                            onDismissRequest = { mechanicExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("All Mechanics") },
                                onClick = {
                                    selectedMechanic = null
                                    mechanicExpanded = false
                                }
                            )
                            if (mechanics.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("Loading…", color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)) },
                                    onClick = {},
                                    enabled = false
                                )
                            } else {
                                mechanics.forEach { mechanic ->
                                    DropdownMenuItem(
                                        text = { Text(mechanic.name) },
                                        onClick = {
                                            selectedMechanic = mechanic
                                            mechanicExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (dateError != null) {
                        Text(dateError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                plateSearch    = ""
                                selectedMechanic = null
                                startDateText  = ""
                                endDateText    = ""
                                dateError      = null
                                truckViewModel.applyFilters(FilterParams())
                            },
                            modifier = Modifier.weight(1f),
                            shape = MaterialTheme.shapes.medium
                        ) { Text("Clear") }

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
                                    employeeId = selectedMechanic?.uid?.ifBlank { null },
                                    startDate  = startTs,
                                    endDate    = endTs
                                )
                                truckViewModel.applyFilters(params)
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            shape = MaterialTheme.shapes.medium
                        ) { Text("Apply", color = Color.White) }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (val state = filteredState) {
                    is Resource.Loading -> {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            repeat(5) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(150.dp)
                                        .shimmerEffect()
                                )
                            }
                        }
                    }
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
                                contentPadding = PaddingValues(
                                    start = 12.dp,
                                    top = 12.dp,
                                    end = 12.dp,
                                    bottom = 12.dp + contentPadding.calculateBottomPadding()
                                ),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                itemsIndexed(
                                    items = state.data,
                                    key = { _, item -> item.id },
                                    contentType = { _, _ -> "report_card" }
                                ) { index, item ->
                                    @OptIn(ExperimentalFoundationApi::class)
                                    Column(modifier = Modifier.animateItemPlacement()) {
                                        AnimatedVisibility(
                                            visible = true,
                                            enter = slideInVertically(
                                                initialOffsetY = { 50 },
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                    stiffness = Spring.StiffnessLow
                                                )
                                            ) + fadeIn(animationSpec = tween(300, delayMillis = index * 50))
                                        ) {
                                            ReportCheckInCard(item = item)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReportCheckInCard(
    modifier: Modifier = Modifier,
    item: TruckCheckIn
) {
    val conditionColor = when (item.condition) {
        "Good"  -> SuccessPale
        "Fair"  -> OrangePale
        "Poor"  -> ErrorPale
        else    -> NeutralPale
    }

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.truckPlate,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(color = conditionColor, shape = MaterialTheme.shapes.extraSmall) {
                    Text(
                        text = item.condition.ifBlank { "—" },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text("${item.make} ${item.model}".trim().ifBlank { "—" }, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
            Text("Driver: ${item.driverName}", color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f))
            Text("By: ${item.checkedInByName}", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f))
            Spacer(modifier = Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Check-In KM", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                    Text("${item.kmDriven} km", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Fuel Level", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                    Text(item.fuelLevel.ifBlank { "—" }, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }

            if (item.conditionNotes.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    color = conditionColor.copy(alpha = 0.3f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Notes: ${item.conditionNotes}",
                        fontSize = 13.sp,
                        modifier = Modifier.padding(10.dp),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Recorded: ${reportCardDateFormat.format(item.checkInTime.toDate())}",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            )
        }
    }
}
