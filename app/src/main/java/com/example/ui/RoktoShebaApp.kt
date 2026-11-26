package com.example.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Bloodtype
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.signOut
import com.example.data.GroundedMode
import com.example.data.RoktoShebaRepository
import com.google.android.gms.location.LocationServices
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class MainDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    DONORS("Donors", Icons.Filled.Bloodtype, Icons.Outlined.Bloodtype, "nav_donors"),
    HOSPITALS("Hospital Beds", Icons.Filled.LocalHospital, Icons.Outlined.LocalHospital, "nav_hospitals"),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoktoShebaMainScreen(
    currentUserId: String,
    initialOpenDonorSignUp: Boolean = false,
    onConsumedDonorSignUp: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: RoktoShebaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                RoktoShebaViewModel(RoktoShebaRepository(db), currentUserId)
            }
        }
    )

    var selectedTab by rememberSaveable { mutableStateOf(MainDestination.DONORS) }
    var showAreaPicker by remember { mutableStateOf(false) }
    var groundedSheetMode by remember { mutableStateOf<GroundedMode?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    if (selectedTab != MainDestination.DONORS) {
        BackHandler { selectedTab = MainDestination.DONORS }
    }

    val donorsState by viewModel.donorsState.collectAsStateWithLifecycle()
    val hospitalsState by viewModel.hospitalsState.collectAsStateWithLifecycle()
    val openRequestsState by viewModel.openBloodRequestsState.collectAsStateWithLifecycle()
    val recentBedReports by viewModel.recentBedReports.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val myDonorProfile by viewModel.myDonorProfile.collectAsStateWithLifecycle()
    val myBloodRequests by viewModel.myBloodRequests.collectAsStateWithLifecycle()
    val userLocation by viewModel.userLocation.collectAsStateWithLifecycle()
    val selectedBloodGroup by viewModel.selectedBloodGroup.collectAsStateWithLifecycle()
    val selectedDivision by viewModel.selectedDivision.collectAsStateWithLifecycle()
    val donorSearchQuery by viewModel.donorSearchQuery.collectAsStateWithLifecycle()
    val hospitalSearchQuery by viewModel.hospitalSearchQuery.collectAsStateWithLifecycle()
    val hospitalFilterMode by viewModel.hospitalFilterMode.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val groundedState by viewModel.groundedState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    @SuppressLint("MissingPermission")
    fun fetchCoarseLocation() {
        val client = LocationServices.getFusedLocationProviderClient(context)
        client.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                viewModel.updateGpsLocation(location.latitude, location.longitude)
            } else {
                scope.launchCatchingSnackbar(snackbarHostState, "GPS signal unavailable. Please pick your area manually.")
            }
        }.addOnFailureListener {
            scope.launchCatchingSnackbar(snackbarHostState, "Unable to read GPS location. Using manual area.")
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            fetchCoarseLocation()
        } else {
            scope.launchCatchingSnackbar(
                snackbarHostState,
                context.getString(R.string.error_no_location_permission)
            )
        }
    }

    fun requestGpsProximity() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            fetchCoarseLocation()
        } else {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = "RoktoSheba",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.primary
                    )
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar {
                        MainDestination.entries.forEach { dest ->
                            val selected = selectedTab == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        MainDestination.entries.forEach { dest ->
                            val selected = selectedTab == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp)
                    ) {
                        when (selectedTab) {
                            MainDestination.DONORS -> {
                                DonorsScreen(
                                    donorsState = donorsState,
                                    openRequestsState = openRequestsState,
                                    myDonorProfile = myDonorProfile,
                                    currentUserId = currentUserId,
                                    userLocation = userLocation,
                                    selectedBloodGroup = selectedBloodGroup,
                                    selectedDivision = selectedDivision,
                                    searchQuery = donorSearchQuery,
                                    isSubmitting = isSubmitting,
                                    openDonorSignUp = initialOpenDonorSignUp,
                                    onConsumedDonorSignUp = onConsumedDonorSignUp,
                                    onOpenGroundedLookup = { mode -> groundedSheetMode = mode },
                                    onSelectBloodGroup = viewModel::setBloodGroupFilter,
                                    onSelectDivision = viewModel::setDivisionFilter,
                                    onSearchQueryChange = viewModel::setDonorSearchQuery,
                                    onOpenAreaPicker = { showAreaPicker = true },
                                    onRequestGps = { requestGpsProximity() },
                                    onSaveDonorProfile = viewModel::saveDonorProfile,
                                    onToggleMyAvailability = viewModel::toggleMyDonorAvailability,
                                    onCreateBloodRequest = viewModel::createBloodRequest,
                                    onMarkRequestFulfilled = viewModel::markRequestFulfilled,
                                    onDeleteRequest = viewModel::deleteRequest
                                )
                            }

                            MainDestination.HOSPITALS -> {
                                HospitalsScreen(
                                    hospitalsState = hospitalsState,
                                    recentReports = recentBedReports,
                                    userLocation = userLocation,
                                    selectedDivision = selectedDivision,
                                    filterMode = hospitalFilterMode,
                                    searchQuery = hospitalSearchQuery,
                                    isSubmitting = isSubmitting,
                                    onOpenGroundedLookup = { mode -> groundedSheetMode = mode },
                                    onSelectDivision = viewModel::setDivisionFilter,
                                    onSelectFilterMode = viewModel::setHospitalFilterMode,
                                    onSearchQueryChange = viewModel::setHospitalSearchQuery,
                                    onOpenAreaPicker = { showAreaPicker = true },
                                    onRequestGps = { requestGpsProximity() },
                                    onSubmitBedReport = viewModel::submitBedReport,
                                    onAddHospital = viewModel::addNewHospital
                                )
                            }

                            MainDestination.PROFILE -> {
                                ProfileScreen(
                                    userProfile = userProfile,
                                    myDonorProfile = myDonorProfile,
                                    myBloodRequests = myBloodRequests,
                                    userLocation = userLocation,
                                    onOpenAreaPicker = { showAreaPicker = true },
                                    onToggleDonorAvailability = viewModel::toggleMyDonorAvailability,
                                    onDeleteDonorProfile = viewModel::deleteMyDonorProfile,
                                    onMarkRequestFulfilled = viewModel::markRequestFulfilled,
                                    onDeleteRequest = viewModel::deleteRequest,
                                    onSignOutClick = {
                                        signOut(
                                            credentialManager = credentialManager,
                                            scope = scope
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAreaPicker) {
        AreaPickerBottomSheet(
            currentAreaLabel = userLocation.label,
            onSelectArea = viewModel::selectManualArea,
            onDismiss = { showAreaPicker = false }
        )
    }

    groundedSheetMode?.let { mode ->
        GroundedFinderBottomSheet(
            initialMode = mode,
            userLocation = userLocation,
            groundedState = groundedState,
            onRunMapsLookup = viewModel::runMapsGroundedLookup,
            onRunSearchLookup = viewModel::runSearchGroundedLookup,
            onDismiss = {
                groundedSheetMode = null
                viewModel.clearGroundedLookup()
            }
        )
    }
}

private fun kotlinx.coroutines.CoroutineScope.launchCatchingSnackbar(
    snackbarHostState: SnackbarHostState,
    message: String
) {
    launch {
        snackbarHostState.showSnackbar(message)
    }
}
