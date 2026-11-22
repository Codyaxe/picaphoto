package com.picaphoto.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class QueryParserTest {

    private val parser = QueryParser(zoneId = ZoneOffset.UTC)
    private val fixedToday = LocalDate.of(2025, 10, 15)

    @Test
    fun parsesVisualPersonAndLastSummer() {
        val parsed = parser.parse(
            rawQuery = "sunset at the beach with Ana last summer",
            knownPeople = listOf("Ana", "Ben"),
            knownPlaces = listOf("Boracay", "Cebu City"),
            placeFilterEnabled = true,
            today = fixedToday,
        )

        assertEquals("sunset at the beach", parsed.visualDescription)
        assertEquals(listOf("Ana"), parsed.personNames)
        assertNotNull(parsed.dateRange)

        val startDate = Instant.ofEpochMilli(parsed.dateRange!!.startMillis).atZone(ZoneOffset.UTC).toLocalDate()
        val endDate = Instant.ofEpochMilli(parsed.dateRange!!.endMillis).atZone(ZoneOffset.UTC).toLocalDate()
        assertEquals(LocalDate.of(2025, 6, 1), startDate)
        assertEquals(LocalDate.of(2025, 8, 31), endDate)
    }

    @Test
    fun parsesYesterdayAndMonthYear() {
        val yesterday = parser.parse(
            rawQuery = "coffee yesterday",
            today = fixedToday,
        )
        assertEquals("coffee", yesterday.visualDescription)
        val yStart = Instant.ofEpochMilli(yesterday.dateRange!!.startMillis).atZone(ZoneOffset.UTC).toLocalDate()
        assertEquals(LocalDate.of(2025, 10, 14), yStart)

        val march = parser.parse(
            rawQuery = "hiking in March 2025",
            today = fixedToday,
        )
        assertEquals("hiking", march.visualDescription)
        val mStart = Instant.ofEpochMilli(march.dateRange!!.startMillis).atZone(ZoneOffset.UTC).toLocalDate()
        val mEnd = Instant.ofEpochMilli(march.dateRange!!.endMillis).atZone(ZoneOffset.UTC).toLocalDate()
        assertEquals(LocalDate.of(2025, 3, 1), mStart)
        assertEquals(LocalDate.of(2025, 3, 31), mEnd)
    }

    @Test
    fun respectsDisabledPlaceFilterWhenMediaLocationDenied() {
        val withLocation = parser.parse(
            rawQuery = "ramen in Cebu City",
            knownPlaces = listOf("Cebu City"),
            placeFilterEnabled = true,
            today = fixedToday,
        )
        assertEquals("Cebu City", withLocation.placeQuery)
        assertEquals("ramen", withLocation.visualDescription)

        val withoutLocation = parser.parse(
            rawQuery = "ramen in Cebu City",
            knownPlaces = listOf("Cebu City"),
            placeFilterEnabled = false,
            today = fixedToday,
        )
        assertNull(withoutLocation.placeQuery)
        assertTrue(withoutLocation.visualDescription.contains("Cebu City"))
    }
}
