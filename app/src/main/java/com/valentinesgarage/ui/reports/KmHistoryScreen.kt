package com.valentinesgarage.ui.reports

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.valentinesgarage.data.model.TruckCheckIn
import com.valentinesgarage.ui.viewmodel.TruckViewModel
import com.valentinesgarage.util.Resource
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KmHistoryScreen(
    initialPlate: String = "",
    truckViewModel: TruckViewModel,
    onNavigateBack: () -> Unit
) {
    var plate by remember { mutableStateOf(initialPlate.uppercase()) }
    val kmHistoryState by truckViewModel.kmHistory.observeAsState()
    val sdf = remember { SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()) }

    LaunchedEffect(initialPlate) {
        if (initialPlate.isNotBlank()) truckViewModel.loadKmHistory(initialPlate)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("KM History", color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = plate,
                    onValueChange = { plate = it.uppercase() },
                    label = { Text("Enter License Plate") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                Button(
                    onClick = { if (plate.isNotBlank()) truckViewModel.loadKmHistory(plate) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Text("Search", color = Color.White)
                }
            }

            when (val state = kmHistoryState) {
                is Resource.Loading -> Box(modifier = Modifier.fillMaxSize()) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                is Resource.Error -> Text(
                    state.message,
                    color = MaterialTheme.colorScheme.error
                )
                is Resource.Success -> {
                    val visits = state.data
                    if (visits.isEmpty()) {
                        Text(
                            "No visits found for plate \"$plate\"",
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        )
                    } else {
                        Text(
                            "${visits.size} visit(s) — ${visits.firstOrNull()?.truckPlate ?: plate}",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(visits) { index, visit ->
                                KmVisitCard(visit = visit, visitNumber = index + 1, sdf = sdf)
                            }
                        }
                    }
                }
                null -> Text(
                    "Enter a plate number and tap Search",
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                )
            }
        }
    }
}

@Composable
private fun KmVisitCard(visit: TruckCheckIn, visitNumber: Int, sdf: SimpleDateFormat) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (visit.kmFlagged) Color(0xFFFFF3E0) else Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Visit #$visitNumber",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (visit.kmFlagged) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = "High KM flag",
                            tint = Color(0xFFE65100),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "HIGH KM",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE65100)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Job Card: ${visit.jobCardNumber.ifBlank { visit.id.take(8) }}",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
            )
            Text(
                "Check-in:  ${sdf.format(visit.checkInTime.toDate())}",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
            )
            visit.checkOutTime?.let {
                Text(
                    "Check-out: ${sdf.format(it.toDate())}",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
            Spacer(modifier = Modifier.height(8.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                KmCell(label = "Check-in KM", value = "${visit.kmDriven}")
                KmCell(label = "Check-out KM", value = visit.checkOutKm?.toString() ?: "—")
                KmCell(
                    label = "Delta",
                    value = visit.kmDelta?.let { "+$it km" } ?: "—",
                    highlight = visit.kmFlagged
                )
            }
        }
    }
}

@Composable
private fun KmCell(label: String, value: String, highlight: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
        Text(
            value,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = if (highlight) Color(0xFFE65100) else MaterialTheme.colorScheme.primary
        )
    }
}
