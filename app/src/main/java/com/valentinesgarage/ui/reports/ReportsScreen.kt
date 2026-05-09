package com.valentinesgarage.ui.reports

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.valentinesgarage.data.model.FilterParams
import com.valentinesgarage.ui.dashboard.CheckInCard
import com.valentinesgarage.ui.viewmodel.TruckViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    truckViewModel: TruckViewModel,
    onNavigateBack: () -> Unit
) {
    var plateSearch by remember { mutableStateOf("") }
    val checkIns by truckViewModel.checkIns.observeAsState(emptyList())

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
            // Filter Card
            Card(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Filter Reports", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = plateSearch,
                            onValueChange = { plateSearch = it.uppercase() },
                            label = { Text("Plate") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        Button(
                            onClick = { 
                                val params = FilterParams(plate = if (plateSearch.isNotEmpty()) plateSearch else null)
                                truckViewModel.applyFilters(params)
                            },
                            modifier = Modifier.padding(start = 8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                        ) {
                            Text("Apply", color = Color.White)
                        }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                if (checkIns.isEmpty()) {
                    Text(
                        text = "No data found for the given filters",
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(checkIns) { item ->
                            CheckInCard(
                                item = item,
                                isAdmin = false, // Simplified for reports
                                onClick = {},
                                onCheckOutClick = {}
                            )
                        }
                    }
                }
            }
        }
    }
}
