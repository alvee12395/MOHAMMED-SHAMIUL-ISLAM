package com.example.model

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class BangladeshArea(
    val division: String,
    val district: String,
    val area: String,
    val latitude: Double,
    val longitude: Double
) {
    val displayLabel: String get() = "$area, $district"
}

data class HospitalSeedTemplate(
    val docId: String,
    val name: String,
    val hospitalType: HospitalType,
    val division: String,
    val district: String,
    val area: String,
    val address: String,
    val hotline: String,
    val latitude: Double,
    val longitude: Double,
    val icuAvailable: Long,
    val icuTotal: Long,
    val ccuAvailable: Long,
    val ccuTotal: Long,
    val generalAvailable: Long,
    val generalTotal: Long,
    val cabinAvailable: Long,
    val cabinTotal: Long,
    val oxygenSupply: OxygenSupplyStatus
)

object BangladeshDirectory {

    val divisions = listOf(
        "All Divisions",
        "Dhaka",
        "Chattogram",
        "Sylhet",
        "Rajshahi",
        "Khulna",
        "Barishal",
        "Rangpur",
        "Mymensingh"
    )

    val areas: List<BangladeshArea> = listOf(
        BangladeshArea("Dhaka", "Dhaka", "Shahbagh", 23.7389, 90.3958),
        BangladeshArea("Dhaka", "Dhaka", "Dhanmondi", 23.7465, 90.3760),
        BangladeshArea("Dhaka", "Dhaka", "Mirpur", 23.8042, 90.3667),
        BangladeshArea("Dhaka", "Dhaka", "Uttara", 23.8759, 90.3795),
        BangladeshArea("Dhaka", "Dhaka", "Gulshan", 23.7925, 90.4078),
        BangladeshArea("Dhaka", "Dhaka", "Banani", 23.7937, 90.4066),
        BangladeshArea("Dhaka", "Dhaka", "Mohammadpur", 23.7662, 90.3589),
        BangladeshArea("Dhaka", "Dhaka", "Motijheel", 23.7330, 90.4172),
        BangladeshArea("Dhaka", "Dhaka", "Mugda", 23.7322, 90.4316),
        BangladeshArea("Dhaka", "Dhaka", "Bashundhara R/A", 23.8191, 90.4526),
        BangladeshArea("Dhaka", "Gazipur", "Tongi / Gazipur Sadar", 23.9999, 90.4203),
        BangladeshArea("Dhaka", "Narayanganj", "Chashara", 23.6238, 90.4996),
        BangladeshArea("Chattogram", "Chattogram", "Chawkbazar", 22.3569, 91.8369),
        BangladeshArea("Chattogram", "Chattogram", "Agrabad", 22.3239, 91.8125),
        BangladeshArea("Chattogram", "Chattogram", "Nasirabad", 22.3646, 91.8231),
        BangladeshArea("Chattogram", "Cumilla", "Kandirpar", 23.4607, 91.1809),
        BangladeshArea("Chattogram", "Cox's Bazar", "Kolatoli / Sadar", 21.4272, 92.0058),
        BangladeshArea("Sylhet", "Sylhet", "Zindabazar", 24.8949, 91.8687),
        BangladeshArea("Sylhet", "Sylhet", "Medical Road", 24.9012, 91.8535),
        BangladeshArea("Rajshahi", "Rajshahi", "Laxmipur", 24.3745, 88.5877),
        BangladeshArea("Rajshahi", "Bogura", "Satmatha", 24.8481, 89.3730),
        BangladeshArea("Khulna", "Khulna", "Boyra", 22.8456, 89.5403),
        BangladeshArea("Khulna", "Jashore", "Chanchra", 23.1664, 89.2081),
        BangladeshArea("Barishal", "Barishal", "Banglabazar", 22.6869, 90.3587),
        BangladeshArea("Rangpur", "Rangpur", "Medical More", 25.7647, 89.2335),
        BangladeshArea("Mymensingh", "Mymensingh", "Charpara", 24.7421, 90.4073)
    )

    val officialBloodBanks: List<BloodBankHelpline> = listOf(
        BloodBankHelpline(
            name = "Bangladesh Red Crescent Blood Center",
            organizationType = "National Blood Service",
            area = "Mohammadpur, Dhaka",
            division = "Dhaka",
            phone = "02-48112687",
            hours = "24/7 Emergency"
        ),
        BloodBankHelpline(
            name = "Sandhani Central Blood Bank (DMCH)",
            organizationType = "Medical Student Voluntary Org",
            area = "Shahbagh / Bakshibazar, Dhaka",
            division = "Dhaka",
            phone = "02-9668690",
            hours = "24/7 Emergency"
        ),
        BloodBankHelpline(
            name = "Quantum Blood Lab",
            organizationType = "Voluntary Blood Bank",
            area = "Shantinagar, Dhaka",
            division = "Dhaka",
            phone = "+8801714010869",
            hours = "24/7 Lab & Cross-Match"
        ),
        BloodBankHelpline(
            name = "Badhan Central Zone (DU)",
            organizationType = "University Donor Network",
            area = "TSC, Dhaka University",
            division = "Dhaka",
            phone = "+8801534982674",
            hours = "8:00 AM - 10:00 PM"
        ),
        BloodBankHelpline(
            name = "Sandhani CMCH Unit",
            organizationType = "Medical Student Voluntary Org",
            area = "Panchlaish, Chattogram",
            division = "Chattogram",
            phone = "031-616625",
            hours = "24/7 Emergency"
        ),
        BloodBankHelpline(
            name = "Sylhet Red Crescent Blood Bank",
            organizationType = "Voluntary Blood Bank",
            area = "Chowhatta, Sylhet",
            division = "Sylhet",
            phone = "0821-714222",
            hours = "24/7 Emergency"
        )
    )

    // Real major healthcare institutions across Bangladesh divisions
    val initialHospitals: List<HospitalSeedTemplate> = listOf(
        HospitalSeedTemplate(
            docId = "bd_dmch_dhaka",
            name = "Dhaka Medical College Hospital",
            hospitalType = HospitalType.GOVERNMENT,
            division = "Dhaka",
            district = "Dhaka",
            area = "Shahbagh",
            address = "Secretariat Rd, Dhaka 1000",
            hotline = "02-55165088",
            latitude = 23.7258,
            longitude = 90.3976,
            icuAvailable = 3,
            icuTotal = 36,
            ccuAvailable = 5,
            ccuTotal = 28,
            generalAvailable = 48,
            generalTotal = 1800,
            cabinAvailable = 4,
            cabinTotal = 60,
            oxygenSupply = OxygenSupplyStatus.AVAILABLE
        ),
        HospitalSeedTemplate(
            docId = "bd_bsmmu_dhaka",
            name = "BSMMU (PG Hospital)",
            hospitalType = HospitalType.GOVERNMENT,
            division = "Dhaka",
            district = "Dhaka",
            area = "Shahbagh",
            address = "Kazi Nazrul Islam Ave, Shahbagh, Dhaka",
            hotline = "02-55165760",
            latitude = 23.7392,
            longitude = 90.3948,
            icuAvailable = 4,
            icuTotal = 40,
            ccuAvailable = 3,
            ccuTotal = 24,
            generalAvailable = 32,
            generalTotal = 900,
            cabinAvailable = 7,
            cabinTotal = 120,
            oxygenSupply = OxygenSupplyStatus.AVAILABLE
        ),
        HospitalSeedTemplate(
            docId = "bd_square_dhanmondi",
            name = "Square Hospitals Ltd.",
            hospitalType = HospitalType.PRIVATE,
            division = "Dhaka",
            district = "Dhaka",
            area = "Dhanmondi",
            address = "18/F Bir Uttam Qazi Nuruzzaman Sarak, Panthapath",
            hotline = "10616",
            latitude = 23.7529,
            longitude = 90.3816,
            icuAvailable = 6,
            icuTotal = 42,
            ccuAvailable = 4,
            ccuTotal = 22,
            generalAvailable = 25,
            generalTotal = 210,
            cabinAvailable = 14,
            cabinTotal = 140,
            oxygenSupply = OxygenSupplyStatus.AVAILABLE
        ),
        HospitalSeedTemplate(
            docId = "bd_evercare_bashundhara",
            name = "Evercare Hospital Dhaka",
            hospitalType = HospitalType.PRIVATE,
            division = "Dhaka",
            district = "Dhaka",
            area = "Bashundhara R/A",
            address = "Plot 81, Block E, Bashundhara R/A, Dhaka",
            hotline = "10678",
            latitude = 23.8101,
            longitude = 90.4312,
            icuAvailable = 7,
            icuTotal = 48,
            ccuAvailable = 5,
            ccuTotal = 26,
            generalAvailable = 30,
            generalTotal = 240,
            cabinAvailable = 18,
            cabinTotal = 135,
            oxygenSupply = OxygenSupplyStatus.AVAILABLE
        ),
        HospitalSeedTemplate(
            docId = "bd_united_gulshan",
            name = "United Hospital Limited",
            hospitalType = HospitalType.PRIVATE,
            division = "Dhaka",
            district = "Dhaka",
            area = "Gulshan",
            address = "Plot 15, Road 71, Gulshan-2, Dhaka",
            hotline = "10666",
            latitude = 23.8048,
            longitude = 90.4158,
            icuAvailable = 4,
            icuTotal = 34,
            ccuAvailable = 2,
            ccuTotal = 20,
            generalAvailable = 19,
            generalTotal = 190,
            cabinAvailable = 9,
            cabinTotal = 110,
            oxygenSupply = OxygenSupplyStatus.AVAILABLE
        ),
        HospitalSeedTemplate(
            docId = "bd_kurmitola_dhaka",
            name = "Kurmitola General Hospital",
            hospitalType = HospitalType.GOVERNMENT,
            division = "Dhaka",
            district = "Dhaka",
            area = "Uttara",
            address = "Tongi Diversion Rd, Dhaka Cantonment",
            hotline = "02-55062388",
            latitude = 23.8199,
            longitude = 90.4090,
            icuAvailable = 5,
            icuTotal = 20,
            ccuAvailable = 4,
            ccuTotal = 14,
            generalAvailable = 64,
            generalTotal = 420,
            cabinAvailable = 6,
            cabinTotal = 30,
            oxygenSupply = OxygenSupplyStatus.AVAILABLE
        ),
        HospitalSeedTemplate(
            docId = "bd_nicvd_dhaka",
            name = "National Institute of Cardiovascular Diseases",
            hospitalType = HospitalType.SPECIALIZED,
            division = "Dhaka",
            district = "Dhaka",
            area = "Mohammadpur",
            address = "Sher-e-Bangla Nagar, Dhaka 1207",
            hotline = "02-48114084",
            latitude = 23.7717,
            longitude = 90.3696,
            icuAvailable = 2,
            icuTotal = 28,
            ccuAvailable = 4,
            ccuTotal = 40,
            generalAvailable = 28,
            generalTotal = 650,
            cabinAvailable = 2,
            cabinTotal = 24,
            oxygenSupply = OxygenSupplyStatus.AVAILABLE
        ),
        HospitalSeedTemplate(
            docId = "bd_cmch_chattogram",
            name = "Chattogram Medical College Hospital",
            hospitalType = HospitalType.GOVERNMENT,
            division = "Chattogram",
            district = "Chattogram",
            area = "Chawkbazar",
            address = "KB Fazlul Kader Rd, Panchlaish, Chattogram",
            hotline = "031-619400",
            latitude = 22.3592,
            longitude = 91.8305,
            icuAvailable = 3,
            icuTotal = 26,
            ccuAvailable = 4,
            ccuTotal = 20,
            generalAvailable = 55,
            generalTotal = 1250,
            cabinAvailable = 5,
            cabinTotal = 45,
            oxygenSupply = OxygenSupplyStatus.AVAILABLE
        ),
        HospitalSeedTemplate(
            docId = "bd_osmani_sylhet",
            name = "Sylhet MAG Osmani Medical College Hospital",
            hospitalType = HospitalType.GOVERNMENT,
            division = "Sylhet",
            district = "Sylhet",
            area = "Medical Road",
            address = "Medical College Rd, Kajolshah, Sylhet",
            hotline = "0821-713667",
            latitude = 24.9012,
            longitude = 91.8535,
            icuAvailable = 4,
            icuTotal = 20,
            ccuAvailable = 3,
            ccuTotal = 16,
            generalAvailable = 44,
            generalTotal = 850,
            cabinAvailable = 3,
            cabinTotal = 36,
            oxygenSupply = OxygenSupplyStatus.AVAILABLE
        ),
        HospitalSeedTemplate(
            docId = "bd_rmch_rajshahi",
            name = "Rajshahi Medical College Hospital",
            hospitalType = HospitalType.GOVERNMENT,
            division = "Rajshahi",
            district = "Rajshahi",
            area = "Laxmipur",
            address = "Medical College Rd, Laxmipur, Rajshahi",
            hotline = "0721-772150",
            latitude = 24.3745,
            longitude = 88.5877,
            icuAvailable = 3,
            icuTotal = 18,
            ccuAvailable = 2,
            ccuTotal = 14,
            generalAvailable = 52,
            generalTotal = 1100,
            cabinAvailable = 4,
            cabinTotal = 32,
            oxygenSupply = OxygenSupplyStatus.AVAILABLE
        ),
        HospitalSeedTemplate(
            docId = "bd_kmch_khulna",
            name = "Khulna Medical College Hospital",
            hospitalType = HospitalType.GOVERNMENT,
            division = "Khulna",
            district = "Khulna",
            area = "Boyra",
            address = "Choto Boyra, Sonadanga, Khulna",
            hotline = "041-761509",
            latitude = 22.8456,
            longitude = 89.5403,
            icuAvailable = 2,
            icuTotal = 14,
            ccuAvailable = 2,
            ccuTotal = 12,
            generalAvailable = 38,
            generalTotal = 500,
            cabinAvailable = 2,
            cabinTotal = 20,
            oxygenSupply = OxygenSupplyStatus.LIMITED
        ),
        HospitalSeedTemplate(
            docId = "bd_mymensingh_mch",
            name = "Mymensingh Medical College Hospital",
            hospitalType = HospitalType.GOVERNMENT,
            division = "Mymensingh",
            district = "Mymensingh",
            area = "Charpara",
            address = "Charpara More, Mymensingh 2200",
            hotline = "091-66063",
            latitude = 24.7421,
            longitude = 90.4073,
            icuAvailable = 2,
            icuTotal = 16,
            ccuAvailable = 3,
            ccuTotal = 14,
            generalAvailable = 46,
            generalTotal = 950,
            cabinAvailable = 3,
            cabinTotal = 25,
            oxygenSupply = OxygenSupplyStatus.AVAILABLE
        )
    )

    fun findAreaByName(areaName: String): BangladeshArea =
        areas.firstOrNull { it.area.equals(areaName, ignoreCase = true) } ?: areas.first()

    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadiusKm * c
    }
}
