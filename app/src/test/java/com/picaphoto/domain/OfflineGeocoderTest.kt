package com.picaphoto.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream

class OfflineGeocoderTest {

    private val geocoder = OfflineGeocoder.createFallback()

    @Test
    fun resolvesNearbyPhilippineCitiesAccurately() {
        val cebu = geocoder.reverseGeocode(10.3157, 123.8854)
        assertNotNull(cebu)
        assertEquals("Cebu City", cebu!!.city)
        assertTrue(cebu.distanceKm < 1.0)

        val boracay = geocoder.reverseGeocode(11.9700, 121.9260)
        assertNotNull(boracay)
        assertEquals("Boracay", boracay!!.city)
        assertTrue(boracay.distanceKm < 5.0)
    }

    @Test
    fun returnsNullOutsideMaxRadius() {
        val midOcean = geocoder.reverseGeocode(0.0, -160.0, maxDistanceKm = 60.0)
        assertNull(midOcean)
    }

    @Test
    fun parsesBinaryGazetteerFormat() {
        val baos = ByteArrayOutputStream()
        DataOutputStream(baos).use { dos ->
            dos.writeInt(0x5047454F) // "PGEO"
            dos.writeShort(1)
            dos.writeInt(1)
            dos.writeFloat(35.6762f)
            dos.writeFloat(139.6503f)
            writeUtf(dos, "Tokyo")
            writeUtf(dos, "Tokyo")
            writeUtf(dos, "JP")
        }

        val cities = OfflineGeocoder.parseBinaryGazetteer(ByteArrayInputStream(baos.toByteArray()))
        assertEquals(1, cities.size)
        val customGeocoder = OfflineGeocoder(cities)
        val match = customGeocoder.reverseGeocode(35.68, 139.65)
        assertNotNull(match)
        assertEquals("Tokyo", match!!.city)
        assertEquals("JP", match.countryCode)
    }

    private fun writeUtf(dos: DataOutputStream, text: String) {
        val bytes = text.toByteArray(Charsets.UTF_8)
        dos.writeShort(bytes.size)
        dos.write(bytes)
    }
}
