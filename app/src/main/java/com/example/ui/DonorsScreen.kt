package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GroundedMode
import com.example.model.BangladeshArea
import com.example.model.BangladeshDirectory
import com.example.model.BloodBankHelpline
import com.example.model.BloodDonor
import com.example.model.BloodGroup
import com.example.model.BloodRequest
import com.example.model.RequestUrgency
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

private enum class DonorsSubTab(val label: String) {
    DONORS("Nearby Donors"),
    REQUESTS("Blood Requests"),
    BANKS("Blood Banks")
}

@Composable
fun DonorsScreen(
    donorsState: UiState<List<DonorWithDistance>>,
    openRequestsState: UiState<List<BloodRequest>>,
    myDonorProfile: BloodDonor?,
    currentUserId: String,
    userLocation: UserLocationAnchor,
    selectedBloodGroup: BloodGroup?,
    selectedDivision: String,
    searchQuery: String,
    isSubmitting: Boolean,
    openDonorSignUp: Boolean = false,
    onConsumedDonorSignUp: () -> Unit = {},
    onOpenGroundedLookup: (GroundedMode) -> Unit = {},
    onSelectBloodGroup: (BloodGroup?) -> Unit,
    onSelectDivision: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenAreaPicker: () -> Unit,
    onRequestGps: () -> Unit,
    onSaveDonorProfile: (String, BloodGroup, BangladeshArea, String, Boolean, Long, Long, String, () -> Unit, (String) -> Unit) -> Unit,
    onToggleMyAvailability: (Boolean) -> Unit,
    onCreateBloodRequest: (String, BloodGroup, Long, String, BangladeshArea, RequestUrgency, String, String, () -> Unit, (String) -> Unit) -> Unit,
    onMarkRequestFulfilled: (String) -> Unit,
    onDeleteRequest: (String) -> Unit
) {
    val context = LocalContext.current
    var activeSubTab by rememberSaveable { mutableStateOf(DonorsSubTab.DONORS) }
    var showDonorForm by remember { mutableStateOf(false) }
    var showRequestForm by remember { mutableStateOf(false) }
    var donorSubmitError by remember { mutableStateOf<String?>(null) }
    var requestSubmitError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(openDonorSignUp) {
        if (openDonorSignUp) {
            showDonorForm = true
            onConsumedDonorSignUp()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DonorsHeroBanner(
                myDonorProfile = myDonorProfile,
                onRegisterOrEditDonor = { showDonorForm = true },
                onPostBloodRequest = { showRequestForm = true }
            )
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
                        .testTag("donors_maps_lookup_button")
                ) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Maps Blood Banks", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { onOpenGroundedLookup(GroundedMode.SEARCH) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("donors_search_lookup_button")
                ) {
                    Icon(Icons.Filled.TravelExplore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Live Search Info", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                DonorsSubTab.entries.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = activeSubTab == tab,
                        onClick = { activeSubTab = tab },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = DonorsSubTab.entries.size
                        ),
                        modifier = Modifier.testTag("subtab_${tab.name.lowercase()}")
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (activeSubTab != DonorsSubTab.BANKS) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (activeSubTab == DonorsSubTab.DONORS) {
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
                            placeholder = { Text("Search donor name, area, or district...") },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("donor_search_input")
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedBloodGroup == null,
                            onClick = { onSelectBloodGroup(null) },
                            label = { Text("All Groups") }
                        )
                        BloodGroup.entries.forEach { bg ->
                            FilterChip(
                                selected = selectedBloodGroup == bg,
                                onClick = {
                                    onSelectBloodGroup(if (selectedBloodGroup == bg) null else bg)
                                },
                                label = { Text(bg.label, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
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
        }

        when (activeSubTab) {
            DonorsSubTab.DONORS -> {
                if (myDonorProfile != null) {
                    item {
                        MyDonorStatusStrip(
                            donor = myDonorProfile,
                            onToggleAvailable = onToggleMyAvailability,
                            onEditClick = { showDonorForm = true }
                        )
                    }
                }
                when (donorsState) {
                    UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                    is UiState.Error -> {
                        item {
                            ErrorCard(message = donorsState.message)
                        }
                    }
                    is UiState.Success -> {
                        val donors = donorsState.data
                        if (donors.isEmpty()) {
                            item {
                                EmptyDonorsStateCard(
                                    onBecomeDonor = { showDonorForm = true },
                                    onViewBloodBanks = { activeSubTab = DonorsSubTab.BANKS }
                                )
                            }
                        } else {
                            items(donors, key = { it.donor.id.ifEmpty { it.donor.userId } }) { item ->
                                DonorCard(
                                    donorWithDistance = item,
                                    isOwnProfile = item.donor.userId == currentUserId,
                                    onCallClick = { dialPhoneNumber(context, item.donor.contactPhone) },
                                    onSmsClick = {
                                        sendSmsToNumber(
                                            context,
                                            item.donor.contactPhone,
                                            "Assalamu Alaikum ${item.donor.donorName}, found your ${item.donor.bloodGroup} donor listing on RoktoSheba. Are you available to donate blood near ${item.donor.area}?"
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            DonorsSubTab.REQUESTS -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Urgent Patient Blood Needs",
                            style = MaterialTheme.typography.titleMedium
                        )
                        FilledTonalButton(
                            onClick = { showRequestForm = true },
                            modifier = Modifier.testTag("post_request_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Post Request")
                        }
                    }
                }

                when (openRequestsState) {
                    UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                    is UiState.Error -> {
                        item { ErrorCard(message = openRequestsState.message) }
                    }
                    is UiState.Success -> {
                        val requests = openRequestsState.data
                        if (requests.isEmpty()) {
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
                                            imageVector = Icons.Filled.VolunteerActivism,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(40.dp)
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = "No open blood requests for this filter",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Need blood urgently at a hospital? Post a request so nearby RoktoSheba donors can call you immediately.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            items(requests, key = { it.id }) { req ->
                                BloodRequestCard(
                                    request = req,
                                    isOwner = req.userId == currentUserId,
                                    onCallClick = { dialPhoneNumber(context, req.contactPhone) },
                                    onFulfillClick = { onMarkRequestFulfilled(req.id) },
                                    onDeleteClick = { onDeleteRequest(req.id) }
                                )
                            }
                        }
                    }
                }
            }

            DonorsSubTab.BANKS -> {
                item {
                    Emergency999Banner(onCall999 = { dialPhoneNumber(context, "999") })
                }
                item {
                    Text(
                        text = "24/7 Verified Blood Banks in Bangladesh",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(BangladeshDirectory.officialBloodBanks, key = { it.name }) { bank ->
                    BloodBankCard(
                        bank = bank,
                        onCallClick = { dialPhoneNumber(context, bank.phone) }
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }

    if (showDonorForm) {
        DonorRegistrationBottomSheet(
            existing = myDonorProfile,
            defaultArea = BangladeshDirectory.findAreaByName(userLocation.label.substringBefore(",")),
            isSubmitting = isSubmitting,
            submitError = donorSubmitError,
            onSave = { name, bg, area, phone, avail, months, count, note ->
                donorSubmitError = null
                onSaveDonorProfile(
                    name,
                    bg,
                    area,
                    phone,
                    avail,
                    months,
                    count,
                    note,
                    {
                        donorSubmitError = null
                        showDonorForm = false
                    },
                    { errMsg ->
                        donorSubmitError = errMsg
                    }
                )
            },
            onDismiss = {
                donorSubmitError = null
                showDonorForm = false
            }
        )
    }

    if (showRequestForm) {
        PostBloodRequestBottomSheet(
            defaultArea = BangladeshDirectory.findAreaByName(userLocation.label.substringBefore(",")),
            isSubmitting = isSubmitting,
            submitError = requestSubmitError,
            onSubmit = { label, bg, bags, hosp, area, urgency, phone, note ->
                requestSubmitError = null
                onCreateBloodRequest(
                    label,
                    bg,
                    bags,
                    hosp,
                    area,
                    urgency,
                    phone,
                    note,
                    {
                        requestSubmitError = null
                        showRequestForm = false
                    },
                    { errMsg ->
                        requestSubmitError = errMsg
                    }
                )
            },
            onDismiss = {
                requestSubmitError = null
                showRequestForm = false
            }
        )
    }
}

@Composable
private fun DonorsHeroBanner(
    myDonorProfile: BloodDonor?,
    onRegisterOrEditDonor: () -> Unit,
    onPostBloodRequest: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_bangladesh),
                contentDescription = "Bangladesh healthcare and blood donation hub",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.25f),
                                Color.Black.copy(alpha = 0.78f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
            ) {
                Text(
                    text = "Save a Life in Bangladesh",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Connect directly with nearby blood donors or post an urgent hospital blood request.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.9f)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onRegisterOrEditDonor,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("register_donor_button")
                    ) {
                        Icon(
                            imageVector = if (myDonorProfile == null) Icons.Filled.Bloodtype else Icons.Filled.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (myDonorProfile == null) "Become a Donor" else "Edit Donor Card",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                        modifier = Modifier.clickable { onPostBloodRequest() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Need Blood",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MyDonorStatusStrip(
    donor: BloodDonor,
    onToggleAvailable: (Boolean) -> Unit,
    onEditClick: () -> Unit
) {
    Surface(
        color = if (donor.available) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = if (donor.available) Icons.Filled.CheckCircle else Icons.Filled.PauseCircle,
                    contentDescription = null,
                    tint = if (donor.available) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Your Donor Card (${donor.bloodGroup})",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = if (donor.available) "Visible to nearby patients in ${donor.area}" else "Paused from public search",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            TextButton(onClick = onEditClick) { Text("Edit") }
            Switch(
                checked = donor.available,
                onCheckedChange = onToggleAvailable
            )
        }
    }
}

@Composable
private fun DonorCard(
    donorWithDistance: DonorWithDistance,
    isOwnProfile: Boolean,
    onCallClick: () -> Unit,
    onSmsClick: () -> Unit
) {
    val donor = donorWithDistance.donor
    val isEligible = donor.lastDonatedMonthsAgo >= 4L || donor.donationCount == 0L

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                BloodGroupBadge(bloodGroup = donor.bloodGroup)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = donor.donorName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isOwnProfile) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "YOU",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${donor.area}, ${donor.district} • ${formatDistanceKm(donorWithDistance.distanceKm)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = if (isEligible) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.tertiaryContainer
                            },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (isEligible) "Ready to Donate" else "Donated ${donor.lastDonatedMonthsAgo}m ago",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isEligible) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (donor.donationCount > 0L) {
                            Text(
                                text = "${donor.donationCount} donations",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                        }
                    }
                }
            }

            if (!donor.note.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = donor.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onCallClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Call ${donor.contactPhone}")
                }
                OutlinedButton(
                    onClick = onSmsClick,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "Send SMS", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("SMS")
                }
            }
        }
    }
}

@Composable
private fun BloodRequestCard(
    request: BloodRequest,
    isOwner: Boolean,
    onCallClick: () -> Unit,
    onFulfillClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val urgency = RequestUrgency.fromRaw(request.urgency)
    val urgencyColor = when (urgency) {
        RequestUrgency.CRITICAL -> MaterialTheme.colorScheme.error
        RequestUrgency.URGENT -> MaterialTheme.colorScheme.tertiary
        RequestUrgency.SCHEDULED -> MaterialTheme.colorScheme.secondary
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, urgencyColor.copy(alpha = 0.45f)),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                BloodGroupBadge(bloodGroup = request.bloodGroup)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = urgencyColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${urgency.label.uppercase()} • ${request.bagsNeeded} Bag(s)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = urgencyColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = formatTimestampShort(request.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = request.patientLabel,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocalHospital,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${request.hospitalName} (${request.area}, ${request.division})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (!request.note.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = request.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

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
                    Text("Call Attendant")
                }
                if (isOwner) {
                    FilledTonalButton(onClick = onFulfillClick, shape = RoundedCornerShape(12.dp)) {
                        Text("Fulfilled")
                    }
                    OutlinedButton(onClick = onDeleteClick, shape = RoundedCornerShape(12.dp)) {
                        Text("Delete")
                    }
                }
            }
        }
    }
}

@Composable
private fun BloodBankCard(
    bank: BloodBankHelpline,
    onCallClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bank.name,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "${bank.organizationType} • ${bank.hours}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = bank.area,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            FilledTonalButton(
                onClick = onCallClick,
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.Call, contentDescription = "Call ${bank.name}", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Call")
            }
        }
    }
}

@Composable
private fun EmptyDonorsStateCard(
    onBecomeDonor: () -> Unit,
    onViewBloodBanks: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Filled.Bloodtype,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "No matching community donors yet",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Be the first donor in this area or contact Bangladesh's 24/7 voluntary blood banks directly.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onBecomeDonor) {
                    Text("Register as Donor")
                }
                OutlinedButton(onClick = onViewBloodBanks) {
                    Text("Blood Banks")
                }
            }
        }
    }
}

@Composable
fun ErrorCard(message: String) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            color = MaterialTheme.colorScheme.onErrorContainer,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun DonorRegistrationBottomSheet(
    existing: BloodDonor?,
    defaultArea: BangladeshArea,
    isSubmitting: Boolean,
    submitError: String?,
    onSave: (String, BloodGroup, BangladeshArea, String, Boolean, Long, Long, String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val googleDisplayName = remember { Firebase.auth.currentUser?.displayName.orEmpty() }
    var donorName by remember(existing?.id) {
        mutableStateOf(existing?.donorName?.takeIf { it.isNotBlank() } ?: googleDisplayName)
    }
    var bloodGroup by remember(existing?.id) {
        mutableStateOf(existing?.let { BloodGroup.fromLabel(it.bloodGroup) } ?: BloodGroup.O_POS)
    }
    var selectedArea by remember(existing?.id) {
        mutableStateOf(existing?.let { BangladeshDirectory.findAreaByName(it.area) } ?: defaultArea)
    }
    var contactPhone by remember(existing?.id) { mutableStateOf(existing?.contactPhone ?: "+8801") }
    var available by remember(existing?.id) { mutableStateOf(existing?.available ?: true) }
    var lastDonatedMonths by remember(existing?.id) {
        mutableStateOf((existing?.lastDonatedMonthsAgo ?: 4L).toString())
    }
    var donationCount by remember(existing?.id) {
        mutableStateOf((existing?.donationCount ?: 0L).toString())
    }
    var note by remember(existing?.id) { mutableStateOf(existing?.note ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existing == null) "Register as Blood Donor" else "Update Donor Profile",
                style = MaterialTheme.typography.headlineSmall
            )

            OutlinedTextField(
                value = donorName,
                onValueChange = { donorName = it },
                label = { Text("Full Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Blood Group", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BloodGroup.entries.forEach { bg ->
                    FilterChip(
                        selected = bloodGroup == bg,
                        onClick = { bloodGroup = bg },
                        label = { Text(bg.label, fontWeight = FontWeight.Bold) }
                    )
                }
            }

            Text("Area in Bangladesh", style = MaterialTheme.typography.labelLarge)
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
                value = contactPhone,
                onValueChange = { contactPhone = it },
                label = { Text("Contact Phone (+8801XXXXXXXXX)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = lastDonatedMonths,
                    onValueChange = { lastDonatedMonths = it.filter(Char::isDigit) },
                    label = { Text("Last Donated (mos)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = donationCount,
                    onValueChange = { donationCount = it.filter(Char::isDigit) },
                    label = { Text("Total Donations") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Availability Note (Optional)") },
                placeholder = { Text("e.g., Available around Shahbagh & Dhanmondi") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Available to donate now", style = MaterialTheme.typography.titleSmall)
                Switch(checked = available, onCheckedChange = { available = it })
            }

            val displayError = validationError ?: submitError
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
                    val trimmedName = donorName.trim()
                    val trimmedPhone = contactPhone.trim()
                    val months = lastDonatedMonths.toLongOrNull() ?: 0L
                    val count = donationCount.toLongOrNull() ?: 0L
                    when {
                        trimmedName.length < 2 -> validationError = "Please enter at least 2 characters for your name."
                        trimmedPhone.length < 6 -> validationError = "Please enter a valid Bangladeshi phone number."
                        months > 120L -> validationError = "Months since last donation must be 0 to 120."
                        count > 500L -> validationError = "Total donations must be 0 to 500."
                        else -> {
                            validationError = null
                            onSave(trimmedName, bloodGroup, selectedArea, trimmedPhone, available, months, count, note)
                        }
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_donor_profile_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text("Save Donor Profile")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PostBloodRequestBottomSheet(
    defaultArea: BangladeshArea,
    isSubmitting: Boolean,
    submitError: String?,
    onSubmit: (String, BloodGroup, Long, String, BangladeshArea, RequestUrgency, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var patientLabel by remember { mutableStateOf("") }
    var bloodGroup by remember { mutableStateOf(BloodGroup.B_POS) }
    var bagsNeeded by remember { mutableStateOf("1") }
    var hospitalName by remember { mutableStateOf("") }
    var selectedArea by remember { mutableStateOf(defaultArea) }
    var urgency by remember { mutableStateOf(RequestUrgency.CRITICAL) }
    var contactPhone by remember { mutableStateOf("+8801") }
    var note by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Post Urgent Blood Request",
                style = MaterialTheme.typography.headlineSmall
            )

            OutlinedTextField(
                value = patientLabel,
                onValueChange = { patientLabel = it },
                label = { Text("Patient / Case Title") },
                placeholder = { Text("e.g., Emergency Surgery / Thalassemia") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Blood Group Needed", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BloodGroup.entries.forEach { bg ->
                    FilterChip(
                        selected = bloodGroup == bg,
                        onClick = { bloodGroup = bg },
                        label = { Text(bg.label, fontWeight = FontWeight.Bold) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = bagsNeeded,
                    onValueChange = { bagsNeeded = it.filter(Char::isDigit) },
                    label = { Text("Bags (1-10)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = contactPhone,
                    onValueChange = { contactPhone = it },
                    label = { Text("Attendant Phone") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.weight(2f)
                )
            }

            OutlinedTextField(
                value = hospitalName,
                onValueChange = { hospitalName = it },
                label = { Text("Hospital Name") },
                placeholder = { Text("e.g., Dhaka Medical College Hospital") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Hospital Area", style = MaterialTheme.typography.labelLarge)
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

            Text("Urgency", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RequestUrgency.entries.forEach { level ->
                    AssistChip(
                        onClick = { urgency = level },
                        label = { Text(level.label) },
                        leadingIcon = if (urgency == level) {
                            { Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Ward / Instructions (Optional)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            val displayError = validationError ?: submitError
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
                    val bags = bagsNeeded.toLongOrNull() ?: 1L
                    when {
                        patientLabel.trim().length < 2 -> validationError = "Enter a patient or case description."
                        hospitalName.trim().length < 3 -> validationError = "Enter the hospital name."
                        contactPhone.trim().length < 6 -> validationError = "Enter a valid phone number."
                        bags !in 1L..10L -> validationError = "Bags needed must be 1 to 10."
                        else -> {
                            validationError = null
                            onSubmit(
                                patientLabel.trim(),
                                bloodGroup,
                                bags,
                                hospitalName.trim(),
                                selectedArea,
                                urgency,
                                contactPhone.trim(),
                                note
                            )
                        }
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("submit_blood_request_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text("Publish Blood Request")
                }
            }
        }
    }
}
