package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GroundedFinderResult
import com.example.data.GroundedFinderService
import com.example.data.RoktoShebaRepository
import com.example.model.BangladeshArea
import com.example.model.BangladeshDirectory
import com.example.model.BedReport
import com.example.model.BloodDonor
import com.example.model.BloodGroup
import com.example.model.BloodRequest
import com.example.model.Hospital
import com.example.model.HospitalType
import com.example.model.OxygenSupplyStatus
import com.example.model.RequestUrgency
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class HospitalFilterMode(val label: String) {
    ALL("All Hospitals"),
    ICU_OPEN("ICU Open"),
    GOVERNMENT("Government"),
    PRIVATE("Private"),
    SPECIALIZED("Specialized")
}

data class DonorWithDistance(
    val donor: BloodDonor,
    val distanceKm: Double
)

data class HospitalWithDistance(
    val hospital: Hospital,
    val distanceKm: Double
)

data class UserLocationAnchor(
    val label: String = "Shahbagh, Dhaka",
    val division: String = "Dhaka",
    val latitude: Double = 23.7389,
    val longitude: Double = 90.3958,
    val gpsActive: Boolean = false
)

class RoktoShebaViewModel(
    private val repository: RoktoShebaRepository,
    val currentUserId: String
) : ViewModel() {

    private val _userLocation = MutableStateFlow(UserLocationAnchor())
    val userLocation: StateFlow<UserLocationAnchor> = _userLocation.asStateFlow()

    private val _selectedBloodGroup = MutableStateFlow<BloodGroup?>(null)
    val selectedBloodGroup: StateFlow<BloodGroup?> = _selectedBloodGroup.asStateFlow()

    private val _selectedDivision = MutableStateFlow("All Divisions")
    val selectedDivision: StateFlow<String> = _selectedDivision.asStateFlow()

    private val _donorSearchQuery = MutableStateFlow("")
    val donorSearchQuery: StateFlow<String> = _donorSearchQuery.asStateFlow()

    private val _hospitalSearchQuery = MutableStateFlow("")
    val hospitalSearchQuery: StateFlow<String> = _hospitalSearchQuery.asStateFlow()

    private val _hospitalFilterMode = MutableStateFlow(HospitalFilterMode.ALL)
    val hospitalFilterMode: StateFlow<HospitalFilterMode> = _hospitalFilterMode.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    private val groundedFinderService by lazy { GroundedFinderService() }

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _groundedState = MutableStateFlow<UiState<GroundedFinderResult>?>(null)
    val groundedState: StateFlow<UiState<GroundedFinderResult>?> = _groundedState.asStateFlow()

    init {
        viewModelScope.launch {
            Firebase.auth.currentUser?.let { user ->
                repository.ensureUserProfile(user)
            }
            repository.seedInitialBangladeshHospitalsIfEmpty()
        }
    }

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            unwrapAndLog(error, "userProfile")
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    val myDonorProfile: StateFlow<BloodDonor?> = repository.observeMyDonorProfile(currentUserId)
        .catch { error ->
            unwrapAndLog(error, "myDonorProfile")
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    val donorsState: StateFlow<UiState<List<DonorWithDistance>>> = combine(
        repository.observeAvailableDonors(),
        _userLocation,
        _selectedBloodGroup,
        _selectedDivision,
        _donorSearchQuery
    ) { donors, anchor, bloodGroup, division, query ->
        val trimmedQuery = query.trim().lowercase()
        donors
            .asSequence()
            .filter { bloodGroup == null || it.bloodGroup.equals(bloodGroup.label, ignoreCase = true) }
            .filter { division == "All Divisions" || it.division.equals(division, ignoreCase = true) }
            .filter { donor ->
                trimmedQuery.isEmpty() ||
                    donor.donorName.lowercase().contains(trimmedQuery) ||
                    donor.area.lowercase().contains(trimmedQuery) ||
                    donor.district.lowercase().contains(trimmedQuery) ||
                    donor.bloodGroup.lowercase().contains(trimmedQuery)
            }
            .map { donor ->
                DonorWithDistance(
                    donor = donor,
                    distanceKm = BangladeshDirectory.distanceKm(
                        anchor.latitude,
                        anchor.longitude,
                        donor.latitude,
                        donor.longitude
                    )
                )
            }
            .sortedBy { it.distanceKm }
            .toList()
    }
        .map<List<DonorWithDistance>, UiState<List<DonorWithDistance>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapAndLog(error, "donors")
            emit(UiState.Error(root.message ?: "Unable to load blood donors"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val hospitalsState: StateFlow<UiState<List<HospitalWithDistance>>> = combine(
        repository.observeHospitals(),
        _userLocation,
        _selectedDivision,
        _hospitalFilterMode,
        _hospitalSearchQuery
    ) { hospitals, anchor, division, mode, query ->
        val trimmedQuery = query.trim().lowercase()
        hospitals
            .asSequence()
            .filter { division == "All Divisions" || it.division.equals(division, ignoreCase = true) }
            .filter { hospital ->
                when (mode) {
                    HospitalFilterMode.ALL -> true
                    HospitalFilterMode.ICU_OPEN -> hospital.icuAvailable > 0L
                    HospitalFilterMode.GOVERNMENT -> HospitalType.fromRaw(hospital.hospitalType) == HospitalType.GOVERNMENT
                    HospitalFilterMode.PRIVATE -> HospitalType.fromRaw(hospital.hospitalType) == HospitalType.PRIVATE
                    HospitalFilterMode.SPECIALIZED -> HospitalType.fromRaw(hospital.hospitalType) == HospitalType.SPECIALIZED
                }
            }
            .filter { hospital ->
                trimmedQuery.isEmpty() ||
                    hospital.name.lowercase().contains(trimmedQuery) ||
                    hospital.area.lowercase().contains(trimmedQuery) ||
                    hospital.district.lowercase().contains(trimmedQuery)
            }
            .map { hospital ->
                HospitalWithDistance(
                    hospital = hospital,
                    distanceKm = BangladeshDirectory.distanceKm(
                        anchor.latitude,
                        anchor.longitude,
                        hospital.latitude,
                        hospital.longitude
                    )
                )
            }
            .sortedBy { it.distanceKm }
            .toList()
    }
        .map<List<HospitalWithDistance>, UiState<List<HospitalWithDistance>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapAndLog(error, "hospitals")
            emit(UiState.Error(root.message ?: "Unable to load hospitals"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val recentBedReports: StateFlow<List<BedReport>> = repository.observeRecentBedReports()
        .map { list ->
            list.sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { error ->
            unwrapAndLog(error, "bedReports")
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val openBloodRequestsState: StateFlow<UiState<List<BloodRequest>>> = combine(
        repository.observeOpenBloodRequests(),
        _selectedBloodGroup,
        _selectedDivision
    ) { requests, bloodGroup, division ->
        requests
            .asSequence()
            .filter { bloodGroup == null || it.bloodGroup.equals(bloodGroup.label, ignoreCase = true) }
            .filter { division == "All Divisions" || it.division.equals(division, ignoreCase = true) }
            .sortedWith(
                compareBy<BloodRequest> {
                    when (RequestUrgency.fromRaw(it.urgency)) {
                        RequestUrgency.CRITICAL -> 0
                        RequestUrgency.URGENT -> 1
                        RequestUrgency.SCHEDULED -> 2
                    }
                }.thenByDescending { it.createdAt?.seconds ?: 0L }
            )
            .toList()
    }
        .map<List<BloodRequest>, UiState<List<BloodRequest>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapAndLog(error, "bloodRequests")
            emit(UiState.Error(root.message ?: "Unable to load blood requests"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val myBloodRequests: StateFlow<List<BloodRequest>> = repository.observeMyBloodRequests(currentUserId)
        .map { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }
        .catch { error ->
            unwrapAndLog(error, "myBloodRequests")
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    fun setBloodGroupFilter(bloodGroup: BloodGroup?) {
        _selectedBloodGroup.value = bloodGroup
    }

    fun setDivisionFilter(division: String) {
        _selectedDivision.value = division
    }

    fun setDonorSearchQuery(query: String) {
        _donorSearchQuery.value = query
    }

    fun setHospitalSearchQuery(query: String) {
        _hospitalSearchQuery.value = query
    }

    fun setHospitalFilterMode(mode: HospitalFilterMode) {
        _hospitalFilterMode.value = mode
    }

    fun selectManualArea(area: BangladeshArea) {
        _userLocation.value = UserLocationAnchor(
            label = area.displayLabel,
            division = area.division,
            latitude = area.latitude,
            longitude = area.longitude,
            gpsActive = false
        )
        viewModelScope.launch {
            repository.updatePreferredArea(currentUserId, area.division, area.area)
        }
    }

    fun updateGpsLocation(latitude: Double, longitude: Double) {
        val nearest = BangladeshDirectory.areas.minByOrNull {
            BangladeshDirectory.distanceKm(latitude, longitude, it.latitude, it.longitude)
        }
        val label = nearest?.let { "Near ${it.area}, ${it.district} (GPS)" } ?: "Current GPS Location"
        _userLocation.value = UserLocationAnchor(
            label = label,
            division = nearest?.division ?: "Dhaka",
            latitude = latitude,
            longitude = longitude,
            gpsActive = true
        )
    }

    fun saveDonorProfile(
        donorName: String,
        bloodGroup: BloodGroup,
        area: BangladeshArea,
        contactPhone: String,
        available: Boolean,
        lastDonatedMonthsAgo: Long,
        donationCount: Long,
        note: String,
        onComplete: () -> Unit,
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.upsertMyDonorProfile(
                donorName = donorName,
                bloodGroup = bloodGroup,
                division = area.division,
                district = area.district,
                area = area.area,
                contactPhone = contactPhone,
                latitude = area.latitude,
                longitude = area.longitude,
                available = available,
                lastDonatedMonthsAgo = lastDonatedMonthsAgo,
                donationCount = donationCount,
                note = note
            )
            _isSubmitting.value = false
            result.fold(
                onSuccess = {
                    _snackbarEvents.tryEmit("Donor profile saved to RoktoSheba directory.")
                    onComplete()
                },
                onFailure = { err ->
                    val message = err.localizedMessage ?: "Failed to save donor profile."
                    onError(message)
                    _snackbarEvents.tryEmit(message)
                }
            )
        }
    }

    fun toggleMyDonorAvailability(available: Boolean) {
        viewModelScope.launch {
            val result = repository.toggleDonorAvailability(available)
            result.fold(
                onSuccess = {
                    val msg = if (available) "You are now listed as Available to donate." else "Your donor listing is paused."
                    _snackbarEvents.tryEmit(msg)
                },
                onFailure = { err ->
                    _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to update availability.")
                }
            )
        }
    }

    fun deleteMyDonorProfile() {
        viewModelScope.launch {
            val result = repository.deleteMyDonorProfile()
            result.fold(
                onSuccess = { _snackbarEvents.tryEmit("Donor profile removed.") },
                onFailure = { err -> _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to remove donor profile.") }
            )
        }
    }

    fun submitBedReport(
        hospital: Hospital,
        icuAvailable: Long,
        ccuAvailable: Long,
        generalAvailable: Long,
        cabinAvailable: Long,
        oxygenSupply: OxygenSupplyStatus,
        note: String,
        onComplete: () -> Unit,
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.submitBedReportAndUpdateHospital(
                hospital = hospital,
                icuAvailable = icuAvailable,
                ccuAvailable = ccuAvailable,
                generalAvailable = generalAvailable,
                cabinAvailable = cabinAvailable,
                oxygenSupply = oxygenSupply,
                note = note
            )
            _isSubmitting.value = false
            result.fold(
                onSuccess = {
                    _snackbarEvents.tryEmit("Live bed counts updated for ${hospital.name}.")
                    onComplete()
                },
                onFailure = { err ->
                    val message = err.localizedMessage ?: "Failed to update hospital beds."
                    onError(message)
                    _snackbarEvents.tryEmit(message)
                }
            )
        }
    }

    fun addNewHospital(
        name: String,
        hospitalType: HospitalType,
        area: BangladeshArea,
        address: String,
        hotline: String,
        icuAvailable: Long,
        icuTotal: Long,
        ccuAvailable: Long,
        ccuTotal: Long,
        generalAvailable: Long,
        generalTotal: Long,
        cabinAvailable: Long,
        cabinTotal: Long,
        oxygenSupply: OxygenSupplyStatus,
        onComplete: () -> Unit,
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.addHospital(
                name = name,
                hospitalType = hospitalType,
                division = area.division,
                district = area.district,
                area = area.area,
                address = address,
                hotline = hotline,
                latitude = area.latitude,
                longitude = area.longitude,
                icuAvailable = icuAvailable,
                icuTotal = icuTotal,
                ccuAvailable = ccuAvailable,
                ccuTotal = ccuTotal,
                generalAvailable = generalAvailable,
                generalTotal = generalTotal,
                cabinAvailable = cabinAvailable,
                cabinTotal = cabinTotal,
                oxygenSupply = oxygenSupply
            )
            _isSubmitting.value = false
            result.fold(
                onSuccess = {
                    _snackbarEvents.tryEmit("$name added to hospital directory.")
                    onComplete()
                },
                onFailure = { err ->
                    val message = err.localizedMessage ?: "Failed to add hospital."
                    onError(message)
                    _snackbarEvents.tryEmit(message)
                }
            )
        }
    }

    fun createBloodRequest(
        patientLabel: String,
        bloodGroup: BloodGroup,
        bagsNeeded: Long,
        hospitalName: String,
        area: BangladeshArea,
        urgency: RequestUrgency,
        contactPhone: String,
        note: String,
        onComplete: () -> Unit,
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.createBloodRequest(
                patientLabel = patientLabel,
                bloodGroup = bloodGroup,
                bagsNeeded = bagsNeeded,
                hospitalName = hospitalName,
                division = area.division,
                area = area.area,
                urgency = urgency,
                contactPhone = contactPhone,
                note = note
            )
            _isSubmitting.value = false
            result.fold(
                onSuccess = {
                    _snackbarEvents.tryEmit("Urgent blood request posted.")
                    onComplete()
                },
                onFailure = { err ->
                    val message = err.localizedMessage ?: "Failed to post blood request."
                    onError(message)
                    _snackbarEvents.tryEmit(message)
                }
            )
        }
    }

    fun markRequestFulfilled(requestId: String) {
        viewModelScope.launch {
            repository.markBloodRequestFulfilled(requestId).fold(
                onSuccess = { _snackbarEvents.tryEmit("Blood request marked as Fulfilled.") },
                onFailure = { err -> _snackbarEvents.tryEmit(err.localizedMessage ?: "Update failed.") }
            )
        }
    }

    fun deleteRequest(requestId: String) {
        viewModelScope.launch {
            repository.deleteBloodRequest(requestId).fold(
                onSuccess = { _snackbarEvents.tryEmit("Blood request deleted.") },
                onFailure = { err -> _snackbarEvents.tryEmit(err.localizedMessage ?: "Delete failed.") }
            )
        }
    }

    fun runMapsGroundedLookup(query: String) {
        val anchor = _userLocation.value
        viewModelScope.launch {
            _groundedState.value = UiState.Loading
            try {
                val result = groundedFinderService.searchNearbyWithGoogleMaps(
                    query = query,
                    areaLabel = anchor.label,
                    latitude = anchor.latitude,
                    longitude = anchor.longitude
                )
                _groundedState.value = UiState.Success(result)
            } catch (_: TimeoutCancellationException) {
                _groundedState.value = UiState.Error("Request timed out after 60 seconds. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Google Maps grounding lookup failed", e)
                _groundedState.value = UiState.Error(
                    e.localizedMessage ?: "Unable to fetch Google Maps results right now."
                )
            }
        }
    }

    fun runSearchGroundedLookup(query: String) {
        val anchor = _userLocation.value
        viewModelScope.launch {
            _groundedState.value = UiState.Loading
            try {
                val result = groundedFinderService.searchWithGoogleSearch(
                    query = query,
                    areaLabel = anchor.label
                )
                _groundedState.value = UiState.Success(result)
            } catch (_: TimeoutCancellationException) {
                _groundedState.value = UiState.Error("Request timed out after 60 seconds. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Google Search grounding lookup failed", e)
                _groundedState.value = UiState.Error(
                    e.localizedMessage ?: "Unable to fetch Google Search results right now."
                )
            }
        }
    }

    fun clearGroundedLookup() {
        _groundedState.value = null
    }

    private fun unwrapAndLog(error: Throwable, streamName: String): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Error observing $streamName", root)
        return root
    }

    private companion object {
        const val TAG = "RoktoShebaVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
