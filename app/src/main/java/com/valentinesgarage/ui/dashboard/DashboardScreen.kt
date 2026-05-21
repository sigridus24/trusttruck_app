package com.valentinesgarage.ui.dashboard

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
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

private val cardDateFormat = SimpleDateFormat("dd MMM yyyy  HH:mm", Locale.getDefault())

// Consistent animation spec used across the entire screen — 350ms FastOutSlowIn
private val screenEasing = FastOutSlowInEasing
private val standardTween = tween<Float>(350, easing = screenEasing)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    truckViewModel: TruckViewModel,
    authViewModel: AuthViewModel,
    onNavigateToCheckIn: () -> Unit,
    onNavigateToService: (String, String) -> Unit,
    onNavigateToCheckOut: (String) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val checkInsState by truckViewModel.checkIns.collectAsStateWithLifecycle()
    val user          by authViewModel.currentUser.collectAsStateWithLifecycle()
    var plateSearch   by remember { mutableStateOf("") }
    var isSearchFocused by remember { mutableStateOf(false) }

    val isAdmin by remember(user) { derivedStateOf { user?.role == "ADMIN" } }

    // Once Room delivers data, hasReceivedData stays true — shimmer only shows on cold start
    var hasReceivedData by remember { mutableStateOf(false) }
    val checkIns = when (val s = checkInsState) {
        is Resource.Success -> {
            if (s.data.isNotEmpty()) hasReceivedData = true
            s.data
        }
        else -> emptyList()
    }

    val searchElevation by animateDpAsState(
        targetValue = if (isSearchFocused) 8.dp else 2.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "search_elevation"
    )

    Scaffold(
        modifier = Modifier.padding(top = contentPadding.calculateTopPadding()),
        containerColor = Color.Transparent,
        floatingActionButton = {
            AnimatedVisibility(
                visible = isAdmin,
                enter = scaleIn(animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(tween(300)),
                exit  = scaleOut() + fadeOut(tween(200))
            ) {
                FloatingActionButton(
                    onClick = onNavigateToCheckIn,
                    modifier = Modifier.padding(bottom = contentPadding.calculateBottomPadding()),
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
            // ── Search bar ─────────────────────────────────────────────────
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
                        focusedBorderColor   = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    )
                )
            }

            // ── Content ────────────────────────────────────────────────────
            Box(modifier = Modifier.weight(1f)) {
                when {
                    checkInsState is Resource.Error -> {
                        Text(
                            text = (checkInsState as Resource.Error).message,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(16.dp),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }

                    // Shimmer only on the very first load (before Room has any data)
                    checkIns.isEmpty() && !hasReceivedData -> {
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
                    }

                    checkIns.isEmpty() -> {
                        Text(
                            text = if (plateSearch.isNotEmpty()) "No trucks matching \"$plateSearch\""
                                   else "No vehicles checked in",
                            modifier = Modifier.align(Alignment.Center),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }

                    else -> {
                        // ── Card list — Room data arrives instantly, no stagger needed ──
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = 12.dp,
                                end = 12.dp,
                                bottom = 80.dp + contentPadding.calculateBottomPadding()
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            @OptIn(ExperimentalFoundationApi::class)
                            itemsIndexed(
                                items = checkIns,
                                key = { _, item -> item.id },
                                contentType = { _, _ -> "checkin_card" }
                            ) { _, item ->
                                CheckInCard(
                                    modifier = Modifier.animateItemPlacement(
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessLow
                                        )
                                    ),
                                    item = item,
                                    isAdmin = isAdmin,
                                    onClick = { 
                                        truckViewModel.getCheckInById(item.id)
                                        onNavigateToService(item.id, item.truckPlate) 
                                    },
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

@Composable
fun CheckInCard(
    modifier: Modifier = Modifier,
    item: TruckCheckIn,
    isAdmin: Boolean,
    onClick: () -> Unit,
    onCheckOutClick: () -> Unit
) {
    val isCheckedOut = item.status == "CHECKED_OUT"

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .bouncingClickable { onClick() },
        colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
        elevation = CardDefaults.elevatedCardElevation(
            defaultElevation = 2.dp,
            pressedElevation  = 6.dp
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

            Spacer(Modifier.height(10.dp))

            Text(
                text = "${item.make} ${item.model}".trim().ifBlank { "Unknown Vehicle" },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(6.dp))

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

            // Photo count indicator
            if (item.photoUris.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        "${item.photoUris.size} photo${if (item.photoUris.size != 1) "s" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.06f))
            Spacer(Modifier.height(8.dp))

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

                // Check-out button only for admins on non-checked-out cards
                AnimatedVisibility(
                    visible = isAdmin && !isCheckedOut,
                    enter = fadeIn(tween(250)) + expandHorizontally(),
                    exit  = fadeOut(tween(200)) + shrinkHorizontally()
                ) {
                    Button(
                        onClick = onCheckOutClick,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier.height(30.dp),
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f),
                            contentColor   = MaterialTheme.colorScheme.secondary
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
    "PENDING"        -> "Pending"
    "IN_PROGRESS"    -> "In Progress"
    "COMPLETE"       -> "Complete"
    "AWAITING_PARTS" -> "Awaiting Parts"
    "CHECKED_OUT"    -> "Checked Out"
    else             -> status
}

@Composable
fun StatusChip(status: String) {
    val (bg, fg) = when (status) {
        "PENDING"        -> OrangePale       to MaterialTheme.colorScheme.primary
        "IN_PROGRESS"    -> NavyPale         to MaterialTheme.colorScheme.primary
        "COMPLETE"       -> SuccessPale      to MaterialTheme.colorScheme.primary
        "AWAITING_PARTS" -> ErrorPale        to MaterialTheme.colorScheme.primary
        "CHECKED_OUT"    -> Color(0xFFE0E0E0) to MaterialTheme.colorScheme.primary
        else             -> MaterialTheme.colorScheme.primary to Color.White
    }

    Surface(color = bg, shape = MaterialTheme.shapes.small) {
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
