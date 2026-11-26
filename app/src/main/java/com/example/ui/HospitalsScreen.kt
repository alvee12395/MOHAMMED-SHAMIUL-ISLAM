package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.GroundedMode
import com.example.model.BangladeshArea
import com.example.model.BangladeshDirectory
import com.example.model.BedReport
import com.example.model.Hospital
import com.example.model.HospitalType
import com.example.model.OxygenSupplyStatus

@Composable
fun HospitalsScreen(
    hospitalsState: UiState<List<HospitalWithDistance>>,
    recentReports: List<BedReport>,
    userLocation: UserLocationAnchor,
    selectedDivision: String,
    filterMode: HospitalFilterMode,
    searchQuery: String,
    isSubmitting: Boolean,
    onOpenGroundedLookup: (GroundedMode) -> Unit = {},
    onSelectDivision: (String) -> Unit,
    onSelectFilterMode: (HospitalFilterMode) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenAreaPicker: () -> Unit,
    onRequestGps: () -> Unit,
    onSubmitBedReport: (Hospital, Long, Long, Long, Long, OxygenSupplyStatus, String, () -> Unit, (String) -> Unit) -> Unit,
    onAddHospital: (String, HospitalType, BangladeshArea, String, String, Long, Long, Long, Long, Long, Long, Long, Long, OxygenSupplyStatus, () -> Unit, (String) -> Unit) -> Unit
) {
    val context = LocalContext.current
    var selectedHospitalForReport by remember { mutableStateOf<Hospital?>(null) }
    var showAddHospitalSheet by remember { mutableStateOf(false) }
    var bedSubmitError by remember { mutableStateOf<String?>(null) }
    var hospitalSubmitError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hospital Bed Availability",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "ICU, CCU, General & Cabin counts across Bangladesh",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = { showAddHospitalSheet = true },
                    modifier = Modifier.testTag("add_hospital_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }

        if (hospitalsState is UiState.Success) {
            val hospitals = hospitalsState.data
            val totalIcu = hospitals.sumOf { it.hospital.icuAvailable }
            val totalCcu = hospitals.sumOf { it.hospital.ccuAvailable }
            val totalGeneral = hospitals.sumOf { it.hospital.generalAvailable }
            item {
                BedSummaryRow(
                    hospitalCount = hospitals.size,
                    icuOpen = totalIcu,
                    ccuOpen = totalCcu,
                    generalOpen = totalGeneral
                )
            }
        }

        item {
            LocationAnchorBar(
                anchor = userLocation,
                onPickAreaClick = onOpenAreaPicker,
                onRequestGpsClick = onRequestGps
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = { onOpenGroundedLookup(GroundedMode.MAPS) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_grounded_lookup_button")
                ) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Live Google Maps", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { onOpenGroundedLookup(GroundedMode.SEARCH) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_search_lookup_button")
                ) {
                    Icon(Icons.Filled.TravelExplore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Google Search", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    placeholder = { Text("Search DMCH, Square, Evercare, Chittagong...") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hospital_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HospitalFilterMode.entries.forEach { mode ->
                        FilterChip(
                            selected = filterMode == mode,
                            onClick = { onSelectFilterMode(mode) },
                            label = { Text(mode.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BangladeshDirectory.divisions.forEach { division ->
                        FilterChip(
                            selected = selectedDivision == division,
                            onClick = { onSelectDivision(division) },
                            label = { Text(division) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        )
                    }
                }
            }
        }

        when (hospitalsState) {
            UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item { ErrorCard(message = hospitalsState.message) }
            }
            is UiState.Success -> {
                val hospitals = hospitalsState.data
                if (hospitals.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalHospital,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No hospitals match this filter",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Try switching division or clearing the search query.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(hospitals, key = { it.hospital.id }) { item ->
                        val latestReport = recentReports.firstOrNull { it.hospitalId == item.hospital.id }
                        HospitalCard(
                            item = item,
                            latestReport = latestReport,
                            onCallClick = { dialPhoneNumber(context, item.hospital.hotline) },
                            onDirectionsClick = {
                                openMapLocation(
                                    context,
                                    item.hospital.latitude,
                                    item.hospital.longitude,
                                    item.hospital.name
                                )
                            },
                            onUpdateBedsClick = { selectedHospitalForReport = item.hospital }
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }

    selectedHospitalForReport?.let { hospital ->
        val hospitalReports = recentReports.filter { it.hospitalId == hospital.id }.take(5)
        UpdateBedReportBottomSheet(
            hospital = hospital,
            recentReports = hospitalReports,
            isSubmitting = isSubmitting,
            submitError = bedSubmitError,
            onSubmit = { icu, ccu, gen, cab, oxygen, note ->
                bedSubmitError = null
                onSubmitBedReport(
                    hospital,
                    icu,
                    ccu,
                    gen,
                    cab,
                    oxygen,
                    note,
                    {
                        bedSubmitError = null
                        selectedHospitalForReport = null
                    },
                    { errMsg ->
                        bedSubmitError = errMsg
                    }
                )
            },
            onDismiss = {
                bedSubmitError = null
                selectedHospitalForReport = null
            }
        )
    }

    if (showAddHospitalSheet) {
        AddHospitalBottomSheet(
            defaultArea = BangladeshDirectory.findAreaByName(userLocation.label.substringBefore(",")),
            isSubmitting = isSubmitting,
            submitError = hospitalSubmitError,
            onSubmit = { name, type, area, addr, phone, icuA, icuT, ccuA, ccuT, genA, genT, cabA, cabT, oxy ->
                hospitalSubmitError = null
                onAddHospital(
                    name,
                    type,
                    area,
                    addr,
                    phone,
                    icuA,
                    icuT,
                    ccuA,
                    ccuT,
                    genA,
                    genT,
                    cabA,
                    cabT,
                    oxy,
                    {
                        hospitalSubmitError = null
                        showAddHospitalSheet = false
                    },
                    { errMsg ->
                        hospitalSubmitError = errMsg
                    }
                )
            },
            onDismiss = {
                hospitalSubmitError = null
                showAddHospitalSheet = false
            }
        )
    }
}

@Composable
private fun BedSummaryRow(
    hospitalCount: Int,
    icuOpen: Long,
    ccuOpen: Long,
    generalOpen: Long
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SummaryStatChip(
            label = "Hospitals",
            value = hospitalCount.toString(),
            container = MaterialTheme.colorScheme.surfaceVariant,
            accent = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        SummaryStatChip(
            label = "ICU Free",
            value = icuOpen.toString(),
            container = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            accent = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
        )
        SummaryStatChip(
            label = "CCU Free",
            value = ccuOpen.toString(),
            container = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
            accent = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.weight(1f)
        )
        SummaryStatChip(
            label = "General",
            value = generalOpen.toString(),
            container = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
            accent = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SummaryStatChip(
    label: String,
    value: String,
    container: androidx.compose.ui.graphics.Color,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = container,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HospitalCard(
    item: HospitalWithDistance,
    latestReport: BedReport?,
    onCallClick: () -> Unit,
    onDirectionsClick: () -> Unit,
    onUpdateBedsClick: () -> Unit
) {
    val hospital = item.hospital
    val type = HospitalType.fromRaw(hospital.hospitalType)
    val oxygen = OxygenSupplyStatus.fromRaw(hospital.oxygenSupply)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = type.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Surface(
                            color = when (oxygen) {
                                OxygenSupplyStatus.AVAILABLE -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                OxygenSupplyStatus.LIMITED -> MaterialTheme.colorScheme.tertiaryContainer
                                OxygenSupplyStatus.OUT -> MaterialTheme.colorScheme.errorContainer
                            },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = oxygen.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = hospital.name,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${hospital.area}, ${hospital.division} • ${formatDistanceKm(item.distanceKm)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = hospital.address,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BedAvailabilityPill(
                    label = "ICU",
                    available = hospital.icuAvailable,
                    total = hospital.icuTotal,
                    modifier = Modifier.weight(1f)
                )
                BedAvailabilityPill(
                    label = "CCU",
                    available = hospital.ccuAvailable,
                    total = hospital.ccuTotal,
                    modifier = Modifier.weight(1f)
                )
                BedAvailabilityPill(
                    label = "General",
                    available = hospital.generalAvailable,
                    total = hospital.generalTotal,
                    modifier = Modifier.weight(1f)
                )
                BedAvailabilityPill(
                    label = "Cabin",
                    available = hospital.cabinAvailable,
                    total = hospital.cabinTotal,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (latestReport != null) {
                    "Last verified by ${latestReport.reporterName} • ${formatTimestampShort(latestReport.createdAt)}"
                } else {
                    "Updated ${formatTimestampShort(hospital.updatedAt)} • Hotline: ${hospital.hotline}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCallClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Call ${hospital.hotline}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(
                    onClick = onUpdateBedsClick,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.EditNote, contentDescription = "Update beds", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Update")
                }
                OutlinedButton(
                    onClick = onDirectionsClick,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(Icons.Filled.Directions, contentDescription = "Open map directions", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UpdateBedReportBottomSheet(
    hospital: Hospital,
    recentReports: List<BedReport>,
    isSubmitting: Boolean,
    submitError: String?,
    onSubmit: (Long, Long, Long, Long, OxygenSupplyStatus, String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var icu by remember { mutableStateOf(hospital.icuAvailable.toString()) }
    var ccu by remember { mutableStateOf(hospital.ccuAvailable.toString()) }
    var general by remember { mutableStateOf(hospital.generalAvailable.toString()) }
    var cabin by remember { mutableStateOf(hospital.cabinAvailable.toString()) }
    var oxygen by remember { mutableStateOf(OxygenSupplyStatus.fromRaw(hospital.oxygenSupply)) }
    var note by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Update Live Bed Count",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = hospital.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = icu,
                    onValueChange = { icu = it.filter(Char::isDigit) },
                    label = { Text("ICU (max ${hospital.icuTotal})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = ccu,
                    onValueChange = { ccu = it.filter(Char::isDigit) },
                    label = { Text("CCU (max ${hospital.ccuTotal})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = general,
                    onValueChange = { general = it.filter(Char::isDigit) },
                    label = { Text("General (max ${hospital.generalTotal})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = cabin,
                    onValueChange = { cabin = it.filter(Char::isDigit) },
                    label = { Text("Cabin (max ${hospital.cabinTotal})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Text("Oxygen Supply Status", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OxygenSupplyStatus.entries.forEach { status ->
                    FilterChip(
                        selected = oxygen == status,
                        onClick = { oxygen = status },
                        label = { Text(status.label) }
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Desk / Ward Note (Optional)") },
                placeholder = { Text("e.g., Confirmed with emergency admission desk") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            val displayError = errorMsg ?: submitError
            if (displayError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = displayError,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Button(
                onClick = {
                    val icuVal = icu.toLongOrNull() ?: -1L
                    val ccuVal = ccu.toLongOrNull() ?: -1L
                    val genVal = general.toLongOrNull() ?: -1L
                    val cabVal = cabin.toLongOrNull() ?: -1L
                    when {
                        icuVal !in 0L..hospital.icuTotal -> errorMsg = "ICU must be 0-${hospital.icuTotal}."
                        ccuVal !in 0L..hospital.ccuTotal -> errorMsg = "CCU must be 0-${hospital.ccuTotal}."
                        genVal !in 0L..hospital.generalTotal -> errorMsg = "General must be 0-${hospital.generalTotal}."
                        cabVal !in 0L..hospital.cabinTotal -> errorMsg = "Cabin must be 0-${hospital.cabinTotal}."
                        else -> {
                            errorMsg = null
                            onSubmit(icuVal, ccuVal, genVal, cabVal, oxygen, note)
                        }
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("submit_bed_report_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text("Submit Live Bed Update")
                }
            }

            if (recentReports.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("Recent Community Reports", style = MaterialTheme.typography.titleSmall)
                recentReports.forEach { report ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "${report.reporterName} • ${formatTimestampShort(report.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "ICU: ${report.icuAvailable} | CCU: ${report.ccuAvailable} | General: ${report.generalAvailable} | Cabin: ${report.cabinAvailable}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (!report.note.isNullOrBlank()) {
                                Text(
                                    text = report.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddHospitalBottomSheet(
    defaultArea: BangladeshArea,
    isSubmitting: Boolean,
    submitError: String?,
    onSubmit: (String, HospitalType, BangladeshArea, String, String, Long, Long, Long, Long, Long, Long, Long, Long, OxygenSupplyStatus) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var hospitalType by remember { mutableStateOf(HospitalType.PRIVATE) }
    var selectedArea by remember { mutableStateOf(defaultArea) }
    var address by remember { mutableStateOf("") }
    var hotline by remember { mutableStateOf("") }
    var icuTotal by remember { mutableStateOf("10") }
    var icuAvail by remember { mutableStateOf("2") }
    var ccuTotal by remember { mutableStateOf("8") }
    var ccuAvail by remember { mutableStateOf("2") }
    var genTotal by remember { mutableStateOf("100") }
    var genAvail by remember { mutableStateOf("18") }
    var cabTotal by remember { mutableStateOf("20") }
    var cabAvail by remember { mutableStateOf("4") }
    var oxygen by remember { mutableStateOf(OxygenSupplyStatus.AVAILABLE) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Add Bangladesh Hospital", style = MaterialTheme.typography.headlineSmall)

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Hospital Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HospitalType.entries.forEach { t ->
                    FilterChip(
                        selected = hospitalType == t,
                        onClick = { hospitalType = t },
                        label = { Text(t.label) }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BangladeshDirectory.areas.forEach { area ->
                    FilterChip(
                        selected = selectedArea.area == area.area,
                        onClick = { selectedArea = area },
                        label = { Text("${area.area}, ${area.district}") }
                    )
                }
            }

            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Street Address") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = hotline,
                onValueChange = { hotline = it },
                label = { Text("Emergency / Admission Hotline") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = icuAvail,
                    onValueChange = { icuAvail = it.filter(Char::isDigit) },
                    label = { Text("ICU Free") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = icuTotal,
                    onValueChange = { icuTotal = it.filter(Char::isDigit) },
                    label = { Text("ICU Total") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = ccuAvail,
                    onValueChange = { ccuAvail = it.filter(Char::isDigit) },
                    label = { Text("CCU Free") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = ccuTotal,
                    onValueChange = { ccuTotal = it.filter(Char::isDigit) },
                    label = { Text("CCU Total") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = genAvail,
                    onValueChange = { genAvail = it.filter(Char::isDigit) },
                    label = { Text("Gen Free") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = genTotal,
                    onValueChange = { genTotal = it.filter(Char::isDigit) },
                    label = { Text("Gen Total") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = cabAvail,
                    onValueChange = { cabAvail = it.filter(Char::isDigit) },
                    label = { Text("Cabin Free") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = cabTotal,
                    onValueChange = { cabTotal = it.filter(Char::isDigit) },
                    label = { Text("Cabin Total") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OxygenSupplyStatus.entries.forEach { status ->
                    FilterChip(
                        selected = oxygen == status,
                        onClick = { oxygen = status },
                        label = { Text(status.label) }
                    )
                }
            }

            val displayError = errorMsg ?: submitError
            if (displayError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = displayError,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Button(
                onClick = {
                    val iA = icuAvail.toLongOrNull() ?: 0L
                    val iT = icuTotal.toLongOrNull() ?: 0L
                    val cA = ccuAvail.toLongOrNull() ?: 0L
                    val cT = ccuTotal.toLongOrNull() ?: 0L
                    val gA = genAvail.toLongOrNull() ?: 0L
                    val gT = genTotal.toLongOrNull() ?: 0L
                    val cbA = cabAvail.toLongOrNull() ?: 0L
                    val cbT = cabTotal.toLongOrNull() ?: 0L
                    when {
                        name.trim().length < 3 -> errorMsg = "Enter a valid hospital name."
                        address.trim().length < 4 -> errorMsg = "Enter a street address."
                        hotline.trim().length < 4 -> errorMsg = "Enter a valid hotline."
                        iA > iT || cA > cT || gA > gT || cbA > cbT -> errorMsg = "Available beds cannot exceed total beds."
                        else -> {
                            errorMsg = null
                            onSubmit(name.trim(), hospitalType, selectedArea, address.trim(), hotline.trim(), iA, iT, cA, cT, gA, gT, cbA, cbT, oxygen)
                        }
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("submit_new_hospital_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text("Save Hospital")
                }
            }
        }
    }
}
