package com.valentinesgarage.ui.checkin

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.valentinesgarage.data.model.DefaultTasks
import com.valentinesgarage.data.model.TruckCheckIn
import com.valentinesgarage.ui.theme.EngineOrange
import com.valentinesgarage.ui.theme.GarageNavy
import com.valentinesgarage.ui.theme.OrangePale
import com.valentinesgarage.ui.viewmodel.AuthViewModel
import com.valentinesgarage.ui.viewmodel.TruckViewModel
import com.valentinesgarage.util.Resource
import kotlinx.coroutines.launch
import java.io.File

// Max number of condition photos allowed per check-in
private const val MAX_PHOTOS = 8

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckInScreen(
    truckViewModel: TruckViewModel,
    authViewModel: AuthViewModel,
    onNavigateBack: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    var plate         by remember { mutableStateOf("") }
    var make          by remember { mutableStateOf("") }
    var model         by remember { mutableStateOf("") }
    var driver        by remember { mutableStateOf("") }
    var ownerPhone    by remember { mutableStateOf("") }
    var km            by remember { mutableStateOf("") }
    var estimatedTime by remember { mutableStateOf("") }
    var conditionNotes by remember { mutableStateOf("") }

    val conditions = listOf("Good", "Fair", "Poor")
    var selectedCondition by remember { mutableStateOf(conditions[0]) }
    var conditionExpanded by remember { mutableStateOf(false) }

    val fuelLevels = listOf("Empty", "Quarter", "Half", "Three-quarter", "Full")
    var selectedFuel by remember { mutableStateOf(fuelLevels[0]) }
    var fuelExpanded by remember { mutableStateOf(false) }

    var showAddTaskDialog by remember { mutableStateOf(false) }

    // ── Task selection state ──────────────────────────────────────────────────
    val defaultTaskStates = remember {
        mutableStateMapOf(*DefaultTasks.tasks.map { it to true }.toTypedArray())
    }
    val customTasks = remember { mutableStateListOf<String>() }

    // ── Photo capture state ───────────────────────────────────────────────────
    val context = LocalContext.current
    val uriListSaver = listSaver<MutableList<Uri>, String>(
        save = { list -> list.map { it.toString() } },
        restore = { strings -> strings.map { it.toUri() }.toMutableStateList() }
    )
    val capturedUris = rememberSaveable(saver = uriListSaver) { mutableStateListOf<Uri>() }
    var currentPhotoUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            currentPhotoUri?.let { uri -> if (!capturedUris.contains(uri)) capturedUris.add(uri) }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            val uri = createTempPhotoUri(context)
            currentPhotoUri = uri
            cameraLauncher.launch(uri)
        } else {
            Toast.makeText(context, "Camera permission required", Toast.LENGTH_SHORT).show()
        }
    }

    // ── ViewModel state ───────────────────────────────────────────────────────
    val checkInState by truckViewModel.checkInState.collectAsStateWithLifecycle()
    val lookupState  by truckViewModel.lookupState.collectAsStateWithLifecycle()
    val currentUser  by authViewModel.currentUser.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val isFormValid = plate.isNotBlank() && driver.isNotBlank() && km.toLongOrNull() != null
    val isAdmin = currentUser?.role == "ADMIN"

    LaunchedEffect(Unit) {
        truckViewModel.resetCheckInState()
    }

    LaunchedEffect(checkInState) {
        if (checkInState is Resource.Success) {
            scope.launch { snackbarHostState.showSnackbar("Truck checked in successfully!") }
            onNavigateBack()
        }
    }

    LaunchedEffect(lookupState) {
        if (lookupState is Resource.Success) {
            val prev = (lookupState as Resource.Success).data
            make = prev.make; model = prev.model; driver = prev.driverName; ownerPhone = prev.ownerPhone
            scope.launch { snackbarHostState.showSnackbar("Previous record found") }
        }
    }

    Scaffold(
        modifier = Modifier.padding(top = contentPadding.calculateTopPadding()),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            AnimatedVisibility(
                visible = isAdmin,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut()
            ) {
                FloatingActionButton(
                    onClick = { showAddTaskDialog = true },
                    modifier = Modifier.padding(bottom = contentPadding.calculateBottomPadding()),
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = Color.White
                ) { Icon(Icons.Default.Add, contentDescription = "Add custom task") }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = 20.dp,
                        top = 20.dp,
                        end = 20.dp,
                        bottom = 20.dp + contentPadding.calculateBottomPadding()
                    ),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                if (!isAdmin) {
                    Text("Only admins can check-in.", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                } else {
                    SectionHeader(Icons.Default.DirectionsCar, "Vehicle Details")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = plate, onValueChange = { plate = it.uppercase() }, label = { Text("Plate *") }, modifier = Modifier.weight(1f), singleLine = true)
                        IconButton(onClick = { truckViewModel.lookupPlate(plate) }, modifier = Modifier.padding(start = 8.dp, top = 8.dp)) {
                            Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.secondary)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = make, onValueChange = { make = it }, label = { Text("Make") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Model") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = driver, onValueChange = { driver = it }, label = { Text("Driver Name *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = ownerPhone, onValueChange = { ownerPhone = it }, label = { Text("Owner Contact") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = km, onValueChange = { km = it }, label = { Text("Odometer *") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), isError = km.isNotEmpty() && km.toLongOrNull() == null)
                        OutlinedTextField(value = estimatedTime, onValueChange = { estimatedTime = it }, label = { Text("Est. Time") }, modifier = Modifier.weight(1f))
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                    SectionHeader(Icons.Default.Assessment, "Vehicle Condition")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExposedDropdownMenuBox(expanded = conditionExpanded, onExpandedChange = { conditionExpanded = !conditionExpanded }, modifier = Modifier.weight(1f)) {
                            OutlinedTextField(value = selectedCondition, onValueChange = {}, readOnly = true, label = { Text("Condition *") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(conditionExpanded) }, modifier = Modifier.menuAnchor().fillMaxWidth())
                            ExposedDropdownMenu(expanded = conditionExpanded, onDismissRequest = { conditionExpanded = false }) {
                                conditions.forEach { DropdownMenuItem(text = { Text(it) }, onClick = { selectedCondition = it; conditionExpanded = false }) }
                            }
                        }
                        ExposedDropdownMenuBox(expanded = fuelExpanded, onExpandedChange = { fuelExpanded = !fuelExpanded }, modifier = Modifier.weight(1f)) {
                            OutlinedTextField(value = selectedFuel, onValueChange = {}, readOnly = true, label = { Text("Fuel *") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(fuelExpanded) }, modifier = Modifier.menuAnchor().fillMaxWidth())
                            ExposedDropdownMenu(expanded = fuelExpanded, onDismissRequest = { fuelExpanded = false }) {
                                fuelLevels.forEach { DropdownMenuItem(text = { Text(it) }, onClick = { selectedFuel = it; fuelExpanded = false }) }
                            }
                        }
                    }
                    OutlinedTextField(value = conditionNotes, onValueChange = { if (it.length <= 500) conditionNotes = it }, label = { Text("Damage Notes") }, modifier = Modifier.fillMaxWidth(), minLines = 3)

                    HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                    SectionHeader(Icons.Default.CameraAlt, "Photos")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (capturedUris.size < MAX_PHOTOS) {
                            item { CameraAddButton(onClick = {
                                if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                    val uri = createTempPhotoUri(context); currentPhotoUri = uri; cameraLauncher.launch(uri)
                                } else permissionLauncher.launch(Manifest.permission.CAMERA)
                            }) }
                        }
                        items(capturedUris) { uri -> PhotoThumbnail(uri, onRemove = { capturedUris.remove(uri) }) }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                    SectionHeader(Icons.Default.Build, "Service Tasks")
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        defaultTaskStates.keys.sorted().forEach { name ->
                            TaskSelectionRow(name, defaultTaskStates[name] == true, onToggle = { defaultTaskStates[name] = !(defaultTaskStates[name] ?: false) })
                        }
                        customTasks.forEach { name ->
                            TaskSelectionRow(name, true, isCustom = true, onToggle = { customTasks.remove(name) })
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (checkInState is Resource.Loading) {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally), color = MaterialTheme.colorScheme.secondary)
                    }
                    
                    Spacer(modifier = Modifier.height(100.dp))
                }
            }

            // ── Fixed Bottom Button Bar — Animated ─────────────────────────
            AnimatedVisibility(
                visible = isFormValid && checkInState !is Resource.Loading,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shadowElevation = 8.dp,
                    color = Color.White
                ) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        Button(
                            onClick = {
                                val taskNames = defaultTaskStates.filter { it.value }.keys.toList() + customTasks
                                val checkIn = TruckCheckIn(truckPlate = plate, make = make, model = model, driverName = driver, ownerPhone = ownerPhone, kmDriven = km.toLongOrNull() ?: 0L, condition = selectedCondition, fuelLevel = selectedFuel, conditionNotes = conditionNotes, estimatedTime = estimatedTime, checkedInBy = currentUser?.uid ?: "", checkedInByName = currentUser?.name ?: "Unknown")
                                truckViewModel.checkInTruck(checkIn, taskNames, capturedUris)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, null, modifier = Modifier.padding(end = 8.dp))
                            Text("CHECK IN TRUCK", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showAddTaskDialog) {
        var taskName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddTaskDialog = false },
            title = { Text("Add Custom Task") },
            text = { OutlinedTextField(value = taskName, onValueChange = { taskName = it }, label = { Text("Task description") }, modifier = Modifier.fillMaxWidth(), singleLine = true) },
            confirmButton = { TextButton(onClick = { if (taskName.isNotBlank()) { customTasks.add(taskName.trim()); showAddTaskDialog = false } }) { Text("Add") } },
            dismissButton = { TextButton(onClick = { showAddTaskDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SectionHeader(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, null, tint = EngineOrange, modifier = Modifier.size(20.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = GarageNavy)
    }
}

@Composable
private fun TaskSelectionRow(taskName: String, checked: Boolean, isCustom: Boolean = false, onToggle: () -> Unit) {
    val scale by animateFloatAsState(targetValue = if (checked) 1f else 0.97f, animationSpec = remember { spring(dampingRatio = Spring.DampingRatioMediumBouncy) }, label = "task_scale")
    Surface(
        modifier = Modifier.fillMaxWidth().graphicsLayer { scaleX = scale; scaleY = scale }.clip(RoundedCornerShape(8.dp)).clickable(onClick = onToggle),
        color = if (checked) OrangePale else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(8.dp),
        border = if (checked) null else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
    ) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Checkbox(checked = checked, onCheckedChange = { onToggle() }, colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.secondary))
            Text(taskName, style = MaterialTheme.typography.bodyMedium, fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal, color = if (checked) GarageNavy else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), modifier = Modifier.weight(1f))
            if (isCustom) Surface(color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f), shape = RoundedCornerShape(4.dp)) {
                Text("Custom", modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CameraAddButton(onClick: () -> Unit) {
    Surface(modifier = Modifier.size(90.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick), color = OrangePale, shape = RoundedCornerShape(12.dp), border = androidx.compose.foundation.BorderStroke(1.5.dp, EngineOrange.copy(alpha = 0.35f))) {
        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(Icons.Default.AddAPhoto, "Take photo", tint = EngineOrange, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(4.dp))
            Text("Add photo", style = MaterialTheme.typography.labelSmall, color = EngineOrange, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PhotoThumbnail(uri: Uri, onRemove: () -> Unit) {
    Box(modifier = Modifier.size(90.dp)) {
        AsyncImage(model = uri, contentDescription = "Photo", modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
        Box(modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(22.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.6f)).clickable(onClick = onRemove), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Close, "Remove", tint = Color.White, modifier = Modifier.size(14.dp))
        }
    }
}

private fun createTempPhotoUri(context: Context): Uri {
    val dir = File(context.cacheDir, "check_in_photos").also { it.mkdirs() }
    val file = File(dir, "photo_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}
