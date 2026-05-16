package com.valentinesgarage.ui.dashboard

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.draw.scale
import com.valentinesgarage.ui.components.EmptyState
import com.valentinesgarage.ui.components.ShimmerList
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.valentinesgarage.data.model.FilterParams
import com.valentinesgarage.data.model.TruckCheckIn
import com.valentinesgarage.ui.theme.ErrorPale
import com.valentinesgarage.ui.theme.NavyPale
import com.valentinesgarage.ui.theme.OrangePale
import com.valentinesgarage.ui.theme.SuccessPale
import com.valentinesgarage.ui.viewmodel.AuthViewModel
import com.valentinesgarage.ui.viewmodel.TruckViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

/**
 * Main dashboard screen listing all active job cards in real time.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    truckViewModel: TruckViewModel,
    authViewModel: AuthViewModel,
    onNavigateToCheckIn: () -> Unit,
    onNavigateToRegister: () -> Unit,
    onNavigateToService: (String, String) -> Unit,
    onNavigateToCheckOut: (String) -> Unit,
    onNavigateToKmHistory: (String) -> Unit = {},
    innerPadding: PaddingValues = PaddingValues(0.dp)
) {
    val checkIns by truckViewModel.checkIns.observeAsState()
    val user by authViewModel.currentUser.observeAsState()
    var plateSearch by remember { mutableStateOf("") }
    
    val refreshScope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }

    fun onRefresh() {
        refreshScope.launch {
            isRefreshing = true
            truckViewModel.applyFilters(FilterParams(plate = plateSearch.ifBlank { null }))
            delay(1000) // Visual feedback
            isRefreshing = false
        }
    }

    Scaffold(
        modifier = Modifier.padding(innerPadding),
        floatingActionButton = {
            if (user?.role == "ADMIN") {
                ExtendedFloatingActionButton(
                    onClick = onNavigateToCheckIn,
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = Color.White,
                    icon = { Icon(Icons.Default.Add, contentDescription = "Check In") },
                    text = { Text("Check In", fontWeight = FontWeight.Bold) }
                )
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {

            // Search bar — filters the live stream via filterParams
            OutlinedTextField(
                value = plateSearch,
                onValueChange = {
                    plateSearch = it.uppercase()
                    truckViewModel.applyFilters(
                        FilterParams(plate = if (it.isNotEmpty()) it else null)
                    )
                },
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                placeholder = { Text("Search by Plate…") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.secondary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.primary
                )
            )

            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = ::onRefresh,
                modifier = Modifier.weight(1f)
            ) {
                when {
                    checkIns == null -> {
                        ShimmerList()
                    }
                    checkIns!!.isEmpty() -> {
                        EmptyState(
                            message = "No active trucks found",
                            icon = Icons.Default.Inventory
                        )
                    }
                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(
                                items = checkIns!!,
                                key = { it.id }
                            ) { item ->
                                Box(modifier = Modifier.animateItem()) {
                                        CheckInCard(
                                            item = item,
                                            isAdmin = user?.role == "ADMIN",
                                            onClick = onNavigateToService,
                                            onCheckOutClick = onNavigateToCheckOut,
                                            onKmHistoryClick = onNavigateToKmHistory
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

/**
 * Card summarising a single truck check-in on the dashboard.
 */
@Composable
fun CheckInCard(
    item: TruckCheckIn,
    isAdmin: Boolean,
    onClick: (String, String) -> Unit,
    onCheckOutClick: (String) -> Unit,
    onKmHistoryClick: ((String) -> Unit)? = null
) {
    val sdf = remember { SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()) }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = spring(
            stiffness = Spring.StiffnessMedium,
            dampingRatio = Spring.DampingRatioNoBouncy
        ),
        label = "scale_card"
    )

    Card(
        modifier = Modifier.fillMaxWidth().scale(scale),
        onClick = { onClick(item.id, item.truckPlate) },
        interactionSource = interactionSource,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.truckPlate,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // U6: KM History icon — visible on all cards
                    if (onKmHistoryClick != null) {
                        IconButton(
                            onClick = { onKmHistoryClick(item.truckPlate) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Default.Timeline,
                                contentDescription = "KM History",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    StatusChip(status = item.status)
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${item.make} ${item.model}".trim().ifBlank { "—" },
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(text = "Driver: ${item.driverName}", color = MaterialTheme.colorScheme.primary)
            Text(
                text = "KM: ${item.kmDriven}",
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
            )

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Checked In: ${item.checkInTime.let { sdf.format(it.toDate()) } ?: "—"}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                )
                if (isAdmin && item.status != "CHECKED_OUT") {
                    TextButton(onClick = { onCheckOutClick(item.id) }) {
                        Text(
                            "Check Out",
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Pill-shaped chip displaying the current job card status with a colour-coded background.
 */
@Composable
fun StatusChip(status: String) {
    val (backgroundColor, textColor) = when (status) {
        "PENDING"        -> Pair(OrangePale, MaterialTheme.colorScheme.primary)
        "IN_PROGRESS"    -> Pair(NavyPale, MaterialTheme.colorScheme.primary)
        "COMPLETE"       -> Pair(SuccessPale, MaterialTheme.colorScheme.primary)
        "AWAITING_PARTS" -> Pair(ErrorPale, MaterialTheme.colorScheme.primary)
        "CHECKED_OUT"    -> Pair(Color(0xFFE0E0E0), MaterialTheme.colorScheme.primary)
        else             -> Pair(MaterialTheme.colorScheme.primary, Color.White)
    }
    Surface(
        color = backgroundColor,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
    ) {
        Text(
            text = status,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}
