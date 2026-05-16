package com.valentinesgarage.ui.checkin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.animation.animateContentSize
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
fun CheckInScreen(
    truckViewModel: TruckViewModel,
    authViewModel: AuthViewModel,
    onShowSnackbar: suspend (String) -> Unit = {},
    onNavigateBack: () -> Unit
) {
    var plate by remember { mutableStateOf("") }
    var make by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var driver by remember { mutableStateOf("") }
    var ownerPhone by remember { mutableStateOf("") }
    var km by remember { mutableStateOf("") }
    var estimatedTime by remember { mutableStateOf("") }
    var conditionNotes by remember { mutableStateOf("") }
    
    val conditions = listOf("Good", "Fair", "Poor")
    var selectedCondition by remember { mutableStateOf(conditions[0]) }
    var conditionExpanded by remember { mutableStateOf(false) }

    val fuelLevels = listOf("Empty", "Quarter", "Half", "Three-quarter", "Full")
    var selectedFuel by remember { mutableStateOf(fuelLevels[0]) }
    var fuelExpanded by remember { mutableStateOf(false) }

    val checkInState by truckViewModel.checkInState.observeAsState()
    val lookupState by truckViewModel.lookupState.observeAsState()
    val currentUser by authViewModel.currentUser.observeAsState()

    LaunchedEffect(checkInState) {
        if (checkInState is Resource.Success) {
            onShowSnackbar("Truck checked in successfully!")
            onNavigateBack()
        }
    }

    LaunchedEffect(lookupState) {
        if (lookupState is Resource.Success) {
            val prev = (lookupState as Resource.Success).data
            make = prev.make
            model = prev.model
            driver = prev.driverName
            ownerPhone = prev.ownerPhone

        }
    }

    Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (currentUser?.role != "ADMIN") {
                Text(
                    "Only administrators can perform vehicle check-in.",
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            } else {

                var vehicleInfoExpanded by remember { mutableStateOf(true) }
                var driverInfoExpanded by remember { mutableStateOf(true) }
                var serviceInfoExpanded by remember { mutableStateOf(true) }

                // Vehicle Info Card
                Card(
                    modifier = Modifier.fillMaxWidth().animateContentSize(),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    onClick = { vehicleInfoExpanded = !vehicleInfoExpanded }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Vehicle Info",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 18.sp,
                            modifier = Modifier.padding(bottom = if (vehicleInfoExpanded) 16.dp else 0.dp)
                        )
                        if (vehicleInfoExpanded) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = plate,
                                    onValueChange = { plate = it.uppercase() },
                                    label = { Text("Truck Registration Plate *") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                IconButton(
                                    onClick = { truckViewModel.lookupPlate(plate) },
                                    modifier = Modifier.padding(start = 8.dp, top = 8.dp)
                                ) {
                                    Icon(Icons.Default.Search, contentDescription = "Lookup Plate", tint = MaterialTheme.colorScheme.secondary)
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                                OutlinedTextField(
                                    value = make,
                                    onValueChange = { make = it },
                                    label = { Text("Make") },
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = model,
                                    onValueChange = { model = it },
                                    label = { Text("Model") },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Driver Info Card
                Card(
                    modifier = Modifier.fillMaxWidth().animateContentSize(),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    onClick = { driverInfoExpanded = !driverInfoExpanded }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Driver Info",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 18.sp,
                            modifier = Modifier.padding(bottom = if (driverInfoExpanded) 16.dp else 0.dp)
                        )
                        if (driverInfoExpanded) {
                            OutlinedTextField(
                                value = driver,
                                onValueChange = { driver = it },
                                label = { Text("Driver Name *") },
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = ownerPhone,
                                onValueChange = { ownerPhone = it },
                                label = { Text("Owner Contact Number") },
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone)
                            )
                        }
                    }
                }

                // Service Info Card
                Card(
                    modifier = Modifier.fillMaxWidth().animateContentSize(),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    onClick = { serviceInfoExpanded = !serviceInfoExpanded }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Service Info",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 18.sp,
                            modifier = Modifier.padding(bottom = if (serviceInfoExpanded) 16.dp else 0.dp)
                        )
                        if (serviceInfoExpanded) {
                            OutlinedTextField(
                                value = km,
                                onValueChange = { km = it },
                                label = { Text("Kilometers Driven *") },
                                modifier = Modifier.fillMaxWidth(),
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                                isError = km.isNotEmpty() && km.toLongOrNull() == null
                            )

                            OutlinedTextField(
                                value = estimatedTime,
                                onValueChange = { estimatedTime = it },
                                label = { Text("Estimated Completion Time (e.g. 4 hours)") },
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                            )

                            Spacer(modifier = Modifier.height(16.dp))
                            Text("Vehicle Condition *", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            ExposedDropdownMenuBox(
                                expanded = conditionExpanded,
                                onExpandedChange = { conditionExpanded = !conditionExpanded }
                            ) {
                                OutlinedTextField(
                                    value = selectedCondition,
                                    onValueChange = {},
                                    readOnly = true,
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = conditionExpanded) },
                                    modifier = Modifier.menuAnchor().fillMaxWidth()
                                )
                                ExposedDropdownMenu(
                                    expanded = conditionExpanded,
                                    onDismissRequest = { conditionExpanded = false }
                                ) {
                                    conditions.forEach { condition ->
                                        DropdownMenuItem(
                                            text = { Text(condition) },
                                            onClick = {
                                                selectedCondition = condition
                                                conditionExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            Text("Fuel Level *", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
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
                                value = conditionNotes,
                                onValueChange = { if (it.length <= 500) conditionNotes = it },
                                label = { Text("Condition Details / Visible Damage") },
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                minLines = 3,
                                supportingText = { Text("${conditionNotes.length} / 500") }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (checkInState is Resource.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        color = MaterialTheme.colorScheme.secondary
                    )
                } else {
                    Button(
                        onClick = {
                            val checkIn = TruckCheckIn(
                                truckPlate = plate,
                                make = make,
                                model = model,
                                driverName = driver,
                                ownerPhone = ownerPhone,
                                kmDriven = km.toLongOrNull() ?: 0L,
                                condition = selectedCondition,
                                fuelLevel = selectedFuel,
                                conditionNotes = conditionNotes,
                                estimatedTime = estimatedTime,
                                checkedInBy = currentUser?.uid ?: "",
                                checkedInByName = currentUser?.name ?: "Unknown"
                            )
                            truckViewModel.checkInTruck(checkIn)
                        },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                        enabled = plate.isNotBlank() && driver.isNotBlank() && km.toLongOrNull() != null
                    ) {
                        Text("Check In Truck", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }

                if (checkInState is Resource.Error) {
                    Text(
                        text = (checkInState as Resource.Error).message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp)
                    )
                }
        }
    }
}
