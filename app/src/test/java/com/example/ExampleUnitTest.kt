package com.example

import com.example.model.BangladeshDirectory
import com.example.model.BloodGroup
import com.example.model.HospitalType
import com.example.model.OxygenSupplyStatus
import com.example.model.RequestUrgency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun distanceKm_betweenShahbaghAndDhanmondi_isRealistic() {
        val shahbagh = BangladeshDirectory.findAreaByName("Shahbagh")
        val dhanmondi = BangladeshDirectory.findAreaByName("Dhanmondi")
        val km = BangladeshDirectory.distanceKm(
            shahbagh.latitude,
            shahbagh.longitude,
            dhanmondi.latitude,
            dhanmondi.longitude
        )
        assertTrue("Expected distance between 1 and 5 km, got $km", km in 1.0..5.0)
    }

    @Test
    fun enums_handleUnknownValuesSafely() {
        assertEquals(BloodGroup.O_POS, BloodGroup.fromLabel("UNKNOWN"))
        assertEquals(BloodGroup.AB_NEG, BloodGroup.fromLabel("AB-"))
        assertEquals(HospitalType.GOVERNMENT, HospitalType.fromRaw("OTHER"))
        assertEquals(OxygenSupplyStatus.AVAILABLE, OxygenSupplyStatus.fromRaw("UNKNOWN"))
        assertEquals(RequestUrgency.URGENT, RequestUrgency.fromRaw("UNKNOWN"))
    }
}
