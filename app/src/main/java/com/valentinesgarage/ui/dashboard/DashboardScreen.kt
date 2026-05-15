package com.valentinesgarage.ui.dashboard

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.valentinesgarage.data.model.FilterParams
import com.valentinesgarage.data.model.TruckCheckIn
import com.valentinesgarage.ui.theme.ErrorPale
import com.valentinesgarage.ui.theme.NavyPale
import com.valentinesgarage.ui.theme.OrangePale
import com.valentinesgarage.ui.theme.SuccessPale
import com.valentinesgarage.ui.viewmodel.AuthViewModel
import com.valentinesgarage.ui.viewmodel.TruckViewModel
import com.valentinesgarage.util.Resource
import com.valentinesgarage.util.bouncingClickable
import com.valentinesgarage.util.shimmerEffect
import java.text.SimpleDateFormat
import java.util.*

private val cardDateFormat = SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault())

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    truckViewModel: TruckViewModel,
    authViewModel: AuthViewModel,
    onNavigateToCheckIn: () -> Unit,
    onNavigateToService: (String, String) -> Unit,
    onNavigateToCheckOut: (String) -> Unit
) {
    val checkInsState by truckViewModel.checkIns.collectAsStateWithLifecycle()
    val user by authViewModel.currentUser.collectAsStateWithLifecycle()
    var plateSearch by remember { mutableStateOf("") }
    var isSearchFocused by remember { mutableStateOf(false) }
    
    val isAdmin by remember(user) { derivedStateOf { user?.role == "ADMIN" } }
    
    var hasReceivedData by remember { mutableStateOf(false) }
    
    val checkIns = when (val state = checkInsState) {
        is Resource.Success -> {
            if (state.data.isNotEmpty()) hasReceivedData = true
            state.data
        }
        else -> emptyList()
    }

    val searchElevation by animateDpAsState(
        targetValue = if (isSearchFocused) 8.dp else 2.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "search_elevation"
    )

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            if (isAdmin) {
                FloatingActionButton(
                    onClick = onNavigateToCheckIn,
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = Color.White,
                    elevation = FloatingActionButtonDefaults.elevation(8.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Check In")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                shadowElevation = searchElevation,
                shape = MaterialTheme.shapes.medium,
                color = Color.White
            ) {
                OutlinedTextField(
                    value = plateSearch,
                    onValueChange = {
                        plateSearch = it.uppercase()
                        truckViewModel.applyFilters(
                            FilterParams(plate = it.ifEmpty { null })
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isSearchFocused = it.isFocused },
                    placeholder = { Text("Search by plate…") },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    )
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                if (checkInsState is Resource.Error) {
                    Text(
                        text = (checkInsState as Resource.Error).message,
                        modifier = Modifier.align(Alignment.Center).padding(16.dp),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyLarge
                    )
                } else if (checkIns.isEmpty() && !hasReceivedData) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        repeat(5) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp)
                                    .shimmerEffect()
                            )
                        }
                    }
                } else if (checkIns.isEmpty()) {
                    Text(
                        text = if (plateSearch.isNotEmpty()) "No trucks matching \"$plateSearch\""
                               else "No vehicles checked in",
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                        style = MaterialTheme.typography.bodyLarge
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 80.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(
                            items = checkIns,
                            key = { _, item -> item.id },
                            contentType = { _, _ -> "checkin_card" }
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
                                    CheckInCard(
                                        item = item,
                                        isAdmin = isAdmin,
                                        onClick = { onNavigateToService(item.id, item.truckPlate) },
                                        onCheckOutClick = { onNavigateToCheckOut(item.id) }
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

@Composable
fun CheckInCard(
    modifier: Modifier = Modifier,
    item: TruckCheckIn,
    isAdmin: Boolean,
    onClick: () -> Unit,
    onCheckOutClick: () -> Unit
) {
    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .bouncingClickable { onClick() },
        colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
        elevation = CardDefaults.elevatedCardElevation(
            defaultElevation = 2.dp,
            pressedElevation = 4.dp
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.padding(20.dp)) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.truckPlate,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold
                )
                StatusChip(status = item.status)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "${item.make} ${item.model}".trim().ifBlank { "Unknown Vehicle" },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = "Driver: ${item.driverName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
                )
                Text(
                    text = "${item.kmDriven} km",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.06f))
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "IN: ${cardDateFormat.format(item.checkInTime.toDate())}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                )

                if (isAdmin && item.status != "CHECKED_OUT") {
                    Button(
                        onClick = onCheckOutClick,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier.height(30.dp),
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f),
                            contentColor = MaterialTheme.colorScheme.secondary
                        ),
                        elevation = null
                    ) {
                        Text(
                            "CHECK OUT",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

private fun statusLabel(status: String) = when (status) {
    "PENDING"       -> "Pending"
    "IN_PROGRESS"   -> "In Progress"
    "COMPLETE"      -> "Complete"
    "AWAITING_PARTS"-> "Awaiting Parts"
    "CHECKED_OUT"   -> "Checked Out"
    else            -> status
}

@Composable
fun StatusChip(status: String) {
    val (bg, fg) = when (status) {
        "PENDING"        -> OrangePale      to MaterialTheme.colorScheme.primary
        "IN_PROGRESS"    -> NavyPale        to MaterialTheme.colorScheme.primary
        "COMPLETE"       -> SuccessPale     to MaterialTheme.colorScheme.primary
        "AWAITING_PARTS" -> ErrorPale       to MaterialTheme.colorScheme.primary
        "CHECKED_OUT"    -> Color(0xFFE0E0E0) to MaterialTheme.colorScheme.primary
        else             -> MaterialTheme.colorScheme.primary to Color.White
    }

    Surface(
        color = bg,
        shape = MaterialTheme.shapes.small
    ) {
        Text(
            text = statusLabel(status),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            letterSpacing = 0.3.sp
        )
    }
}
