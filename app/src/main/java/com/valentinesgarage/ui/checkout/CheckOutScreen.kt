package com.valentinesgarage.ui.checkout

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.valentinesgarage.data.model.TruckCheckIn
import com.valentinesgarage.ui.theme.SuccessPale
import com.valentinesgarage.ui.viewmodel.AuthViewModel
import com.valentinesgarage.ui.viewmodel.TruckViewModel
import com.valentinesgarage.util.Resource
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.combine
import java.text.SimpleDateFormat
import java.util.*

private val dateFormat = SimpleDateFormat("dd MMM yyyy  HH:mm", Locale.getDefault())

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckOutScreen(
    jobCardId: String,
    truckViewModel: TruckViewModel,
    authViewModel: AuthViewModel,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    var km    by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val fuelLevels = listOf("Empty", "Quarter", "Half", "Three-quarter", "Full")
    var selectedFuel  by remember { mutableStateOf(fuelLevels[0]) }
    var fuelExpanded  by remember { mutableStateOf(false) }

    val checkOutState    by truckViewModel.checkOutState.collectAsStateWithLifecycle()
    val singleCheckInRes by truckViewModel.singleCheckIn.collectAsStateWithLifecycle()
    val user             by authViewModel.currentUser.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        truckViewModel.resetCheckOutState()
    }

    LaunchedEffect(jobCardId) {
        truckViewModel.getCheckInById(jobCardId)
    }

    LaunchedEffect(checkOutState) {
        if (checkOutState is Resource.Success) {
            scope.launch { snackbarHostState.showSnackbar("Vehicle checked out successfully!") }
        }
    }

    val checkInRes by remember(jobCardId, truckViewModel) {
        combine(
            truckViewModel.checkIns,
            truckViewModel.singleCheckIn
        ) { listRes, singleRes ->
            if (singleRes is Resource.Success && singleRes.data.id == jobCardId) {
                Resource.Success(singleRes.data)
            } else if (listRes is Resource.Success) {
                val found = listRes.data.find { it.id == jobCardId }
                if (found != null) {
                    Resource.Success(found)
                } else {
                    if (singleRes is Resource.Error) Resource.Error(singleRes.message)
                    else Resource.Loading
                }
            } else {
                if (singleRes is Resource.Error) Resource.Error(singleRes.message)
                else Resource.Loading
            }
        }
    }.collectAsStateWithLifecycle(Resource.Loading)
    val checkIn = (checkInRes as? Resource.Success)?.data
    val alreadyCheckedOut = checkIn?.status == "CHECKED_OUT"

    Box(modifier = Modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding())) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 24.dp,
                    top = 24.dp,
                    end = 24.dp,
                    bottom = 24.dp + contentPadding.calculateBottomPadding()
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // ── Loading skeleton ─────────────────────────────────────────────
            if (checkIn == null && singleCheckInRes is Resource.Loading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            // ── Check-in summary card ────────────────────────────────────────
            AnimatedVisibility(
                visible = checkIn != null,
                enter = remember { 
                    fadeIn(tween(350)) + slideInVertically(
                        initialOffsetY = { 40 },
                        animationSpec = tween(350, easing = FastOutSlowInEasing)
                    )
                }
            ) {
                checkIn?.let { ci ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    ci.truckPlate,
                                    fontWeight = FontWeight.ExtraBold,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    ci.jobCardNumber,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.07f))
                            Spacer(Modifier.height(10.dp))

                            SummaryRow("Driver", ci.driverName)
                            SummaryRow("Check-In KM", "${ci.kmDriven} km")
                            SummaryRow("Check-In Fuel", ci.fuelLevel)
                            SummaryRow("Condition", ci.condition)
                            if (ci.conditionNotes.isNotBlank()) {
                                SummaryRow("Notes", ci.conditionNotes)
                            }
                        }
                    }
                }
            }

            // ══════════════════════════════════════════════════════════════════
            // BRANCH: Already checked out → read-only summary
            // ══════════════════════════════════════════════════════════════════
            AnimatedVisibility(
                visible = alreadyCheckedOut,
                enter = remember { fadeIn(tween(400)) + expandVertically() },
                exit = remember { fadeOut(tween(200)) + shrinkVertically() }
            ) {
                checkIn?.let { ci ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Checked-out banner
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = SuccessPale,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF388E3C),
                                    modifier = Modifier.size(28.dp)
                                )
                                Column {
                                    Text(
                                        "Vehicle Checked Out",
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF1B5E20),
                                        fontSize = 15.sp
                                    )
                                    ci.checkOutTime?.let { ts ->
                                        Text(
                                            dateFormat.format(ts.toDate()),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF2E7D32).copy(alpha = 0.75f)
                                        )
                                    }
                                }
                            }
                        }

                        // Check-out details card
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    "Check-Out Details",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Spacer(Modifier.height(10.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.07f))
                                Spacer(Modifier.height(10.dp))

                                SummaryRow("Check-Out KM", "${ci.checkOutKm ?: "—"} km")
                                SummaryRow("Fuel at Check-Out", ci.checkOutFuelLevel ?: "—")
                                ci.kmDelta?.let { delta ->
                                    SummaryRow(
                                        "KM Driven",
                                        "$delta km${if (ci.kmFlagged) "  ⚠ Flagged" else ""}"
                                    )
                                }
                                if (ci.checkOutNotes.isNotBlank()) {
                                    SummaryRow("Notes", ci.checkOutNotes)
                                }
                            }
                        }
                    }
                }
            }

            // ══════════════════════════════════════════════════════════════════
            // BRANCH: Not yet checked out → editable form
            // ══════════════════════════════════════════════════════════════════
            AnimatedVisibility(
                visible = !alreadyCheckedOut && checkIn != null,
                enter = remember { fadeIn(tween(350)) + expandVertically() },
                exit = remember { fadeOut(tween(200)) + shrinkVertically() }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {

                    OutlinedTextField(
                        value = km,
                        onValueChange = { km = it },
                        label = { Text("Check-Out KM *") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = km.isNotEmpty() &&
                            (km.toLongOrNull() ?: -1) < (checkIn?.kmDriven ?: 0),
                        supportingText = {
                            if (km.isNotEmpty() && (km.toLongOrNull() ?: -1) < (checkIn?.kmDriven ?: 0)) {
                                Text("Must be ≥ check-in KM (${checkIn?.kmDriven})", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    )

                    Text(
                        "Fuel Level at Check-Out *",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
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
                                    onClick = { selectedFuel = level; fuelExpanded = false }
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
                                    truckViewModel.updateCheckOut(
                                        jobCardId,
                                        km.toLongOrNull() ?: 0L,
                                        selectedFuel,
                                        notes
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            shape = RoundedCornerShape(10.dp),
                            enabled = km.toLongOrNull() != null &&
                                km.toLongOrNull()!! >= (checkIn?.kmDriven ?: 0)
                        ) {
                            Icon(
                                Icons.Default.ExitToApp,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                            Text(
                                "COMPLETE CHECK-OUT",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        }
                    }

                    AnimatedVisibility(visible = checkOutState is Resource.Error) {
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

            Spacer(Modifier.height(24.dp))
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = contentPadding.calculateBottomPadding())
        )
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
            fontWeight = FontWeight.Medium
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
        )
    }
}
