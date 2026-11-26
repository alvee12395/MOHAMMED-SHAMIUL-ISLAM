package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class BloodGroup(val label: String) {
    A_POS("A+"),
    A_NEG("A-"),
    B_POS("B+"),
    B_NEG("B-"),
    O_POS("O+"),
    O_NEG("O-"),
    AB_POS("AB+"),
    AB_NEG("AB-");

    companion object {
        fun fromLabel(raw: String): BloodGroup =
            entries.firstOrNull { it.label.equals(raw.trim(), ignoreCase = true) } ?: O_POS
    }
}

enum class HospitalType(val label: String) {
    GOVERNMENT("Government"),
    PRIVATE("Private"),
    SPECIALIZED("Specialized");

    companion object {
        fun fromRaw(raw: String): HospitalType =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: GOVERNMENT
    }
}

enum class OxygenSupplyStatus(val label: String) {
    AVAILABLE("Oxygen Ready"),
    LIMITED("Limited Oxygen"),
    OUT("Oxygen Out");

    companion object {
        fun fromRaw(raw: String): OxygenSupplyStatus =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: AVAILABLE
    }
}

enum class RequestUrgency(val label: String) {
    CRITICAL("Critical"),
    URGENT("Urgent"),
    SCHEDULED("Scheduled");

    companion object {
        fun fromRaw(raw: String): RequestUrgency =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: URGENT
    }
}

enum class RequestStatus(val label: String) {
    OPEN("Open"),
    FULFILLED("Fulfilled");

    companion object {
        fun fromRaw(raw: String): RequestStatus =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val preferredDivision: String = "Dhaka",
    val preferredArea: String = "Shahbagh",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BloodDonor(
    @DocumentId val id: String = "",
    val userId: String = "",
    val donorName: String = "",
    val bloodGroup: String = "O+",
    val division: String = "Dhaka",
    val district: String = "Dhaka",
    val area: String = "Dhanmondi",
    val contactPhone: String = "",
    val latitude: Double = 23.7465,
    val longitude: Double = 90.3760,
    val available: Boolean = true,
    val lastDonatedMonthsAgo: Long = 4L,
    val donationCount: Long = 0L,
    val note: String? = null,
    val country: String = "BD",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Hospital(
    @DocumentId val id: String = "",
    val submittedByUid: String = "",
    val name: String = "",
    val hospitalType: String = HospitalType.GOVERNMENT.name,
    val division: String = "Dhaka",
    val district: String = "Dhaka",
    val area: String = "Shahbagh",
    val address: String = "",
    val hotline: String = "",
    val latitude: Double = 23.7258,
    val longitude: Double = 90.3976,
    val icuAvailable: Long = 0L,
    val icuTotal: Long = 0L,
    val ccuAvailable: Long = 0L,
    val ccuTotal: Long = 0L,
    val generalAvailable: Long = 0L,
    val generalTotal: Long = 0L,
    val cabinAvailable: Long = 0L,
    val cabinTotal: Long = 0L,
    val oxygenSupply: String = OxygenSupplyStatus.AVAILABLE.name,
    val country: String = "BD",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val totalAvailableBeds: Long
        get() = icuAvailable + ccuAvailable + generalAvailable + cabinAvailable
}

@Keep
@IgnoreExtraProperties
data class BedReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val hospitalId: String = "",
    val hospitalName: String = "",
    val reporterName: String = "",
    val icuAvailable: Long = 0L,
    val ccuAvailable: Long = 0L,
    val generalAvailable: Long = 0L,
    val cabinAvailable: Long = 0L,
    val note: String? = null,
    val country: String = "BD",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BloodRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val patientLabel: String = "",
    val bloodGroup: String = "O+",
    val bagsNeeded: Long = 1L,
    val hospitalName: String = "",
    val division: String = "Dhaka",
    val area: String = "Shahbagh",
    val urgency: String = RequestUrgency.URGENT.name,
    val contactPhone: String = "",
    val status: String = RequestStatus.OPEN.name,
    val note: String? = null,
    val country: String = "BD",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class BloodBankHelpline(
    val name: String,
    val organizationType: String,
    val area: String,
    val division: String,
    val phone: String,
    val hours: String
)
