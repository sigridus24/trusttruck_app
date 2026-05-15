package com.valentinesgarage.ui.checkout

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.valentinesgarage.data.model.TruckCheckIn
import com.valentinesgarage.ui.viewmodel.AuthViewModel
import com.valentinesgarage.ui.viewmodel.TruckViewModel
import com.valentinesgarage.util.Resource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckOutScreen(
    jobCardId: String,
    truckViewModel: TruckViewModel,
    authViewModel: AuthViewModel,
    onNavigateBack: () -> Unit
) {
    var km by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    
    val fuelLevels = listOf("Empty", "Quarter", "Half", "Three-quarter", "Full")
    var selectedFuel by remember { mutableStateOf(fuelLevels[0]) }
    var fuelExpanded by remember { mutableStateOf(false) }

    val checkOutState by truckViewModel.checkOutState.observeAsState()
    val singleCheckInRes by truckViewModel.singleCheckIn.observeAsState()
    val user by authViewModel.currentUser.observeAsState()

    LaunchedEffect(jobCardId) {
        truckViewModel.getCheckInById(jobCardId)
    }

    LaunchedEffect(checkOutState) {
        if (checkOutState is Resource.Success) {
            onNavigateBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Check-Out", color = Color.White) },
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
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            if (singleCheckInRes is Resource.Success) {
                val checkIn = (singleCheckInRes as Resource.Success).data
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Check-In Summary", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Plate: ${checkIn.truckPlate}", color = MaterialTheme.colorScheme.primary)
                        Text("Driver: ${checkIn.driverName}", color = MaterialTheme.colorScheme.primary)
                        Text("Check-In KM: ${checkIn.kmDriven}", color = MaterialTheme.colorScheme.primary)
                        Text("Check-In Fuel: ${checkIn.fuelLevel}", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            OutlinedTextField(
                value = km,
                onValueChange = { km = it },
                label = { Text("Check-Out KM *") },
                modifier = Modifier.fillMaxWidth(),
                isError = km.isNotEmpty() && (km.toLongOrNull() ?: -1) < ((singleCheckInRes as? Resource.Success)?.data?.kmDriven ?: 0)
            )

            Text("Fuel Level at Check-Out *", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            ExposedDropdownMenuBox(
                expanded = fuelExpanded,
                onExpandedChange = { fuelExpanded = !fuelExpanded }
            ) {
                OutlinedTextField(
                    value = selectedFuel,
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = fuelExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = fuelExpanded,
                    onDismissRequest = { fuelExpanded = false }
                ) {
                    fuelLevels.forEach { level ->
                        DropdownMenuItem(
                            text = { Text(level) },
                            onClick = {
                                selectedFuel = level
                                fuelExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Vehicle Condition Notes") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )

            if (checkOutState is Resource.Loading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    color = MaterialTheme.colorScheme.secondary
                )
            } else {
                Button(
                    onClick = {
                        if (user?.role == "ADMIN") {
                            truckViewModel.updateCheckOut(jobCardId, km.toLongOrNull() ?: 0L, selectedFuel, notes)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                    enabled = km.toLongOrNull() != null && km.toLongOrNull()!! >= ((singleCheckInRes as? Resource.Success)?.data?.kmDriven ?: 0)
                ) {
                    Text("COMPLETE CHECK-OUT", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            if (checkOutState is Resource.Error) {
                Text(
                    text = (checkOutState as Resource.Error).message,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }
}
