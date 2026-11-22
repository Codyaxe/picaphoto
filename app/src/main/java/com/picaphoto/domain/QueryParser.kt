package com.picaphoto.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/**
 * Parses natural-language photo queries into a visual description plus structured filters
 * for relative/absolute dates, places, and user-named people.
 */
class QueryParser(
    private val zoneId: ZoneId = ZoneId.systemDefault(),
) {
    fun parse(
        rawQuery: String,
        knownPeople: List<String> = emptyList(),
        knownPlaces: List<String> = emptyList(),
        placeFilterEnabled: Boolean = true,
        today: LocalDate = LocalDate.now(zoneId),
    ): ParsedQuery {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) {
            return ParsedQuery(
                rawQuery = rawQuery,
                visualDescription = "",
                dateRange = null,
                placeQuery = null,
                personNames = emptyList(),
            )
        }

        var working = trimmed
        val extractedPeople = LinkedHashSet<String>()

        // 1. Extract explicit date expressions first
        val (dateRange, afterDate) = extractDateRange(working, today)
        working = afterDate

        // 2. Match known user-named people (case-insensitive, word boundary)
        val sortedPeople = knownPeople
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .sortedByDescending { it.length }

        for (person in sortedPeople) {
            val regex = Regex("\\b(?:with\\s+)?${Regex.escape(person)}\\b", RegexOption.IGNORE_CASE)
            if (regex.containsMatchIn(working)) {
                extractedPeople += person
                working = regex.replace(working, " ")
            }
        }

        // Also support "with <CapitalizedName>" when not yet in knownPeople
        val withPattern = Regex("\\bwith\\s+([A-Z][a-z]{1,24})(?:\\s+and\\s+([A-Z][a-z]{1,24}))?\\b")
        withPattern.findAll(working).forEach { match ->
            val first = match.groupValues[1]
            if (first.lowercase() !in STOP_WORDS) {
                extractedPeople += first
            }
            val second = match.groupValues[2]
            if (second.isNotEmpty() && second.lowercase() !in STOP_WORDS) {
                extractedPeople += second
            }
        }
        if (extractedPeople.isNotEmpty()) {
            working = withPattern.replace(working, " ")
        }

        // 3. Extract place filter if ACCESS_MEDIA_LOCATION is granted
        var extractedPlace: String? = null
        if (placeFilterEnabled) {
            val sortedPlaces = knownPlaces
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .sortedByDescending { it.length }

            for (place in sortedPlaces) {
                val regex = Regex("\\b(?:in|at|near)\\s+${Regex.escape(place)}\\b|\\b${Regex.escape(place)}\\b", RegexOption.IGNORE_CASE)
                if (regex.containsMatchIn(working)) {
                    extractedPlace = place
                    working = regex.replace(working, " ")
                    break
                }
            }

            if (extractedPlace == null) {
                val placeRegex = Regex("\\b(?:in|near)\\s+([A-Z][a-zA-Z]+(?:\\s+[A-Z][a-zA-Z]+)?)\\b")
                val match = placeRegex.find(working)
                if (match != null) {
                    val candidate = match.groupValues[1].trim()
                    if (candidate.lowercase() !in MONTH_MAP && candidate.lowercase() !in STOP_WORDS) {
                        extractedPlace = candidate
                        working = working.removeRange(match.range)
                    }
                }
            }
        }

        val cleanedVisual = working
            .replace(Regex("\\b(?:with|and|from|during)\\s*$"), "")
            .replace(Regex("\\s+"), " ")
            .trim()

        return ParsedQuery(
            rawQuery = rawQuery,
            visualDescription = cleanedVisual,
            dateRange = dateRange,
            placeQuery = extractedPlace,
            personNames = extractedPeople.toList(),
        )
    }

    private fun extractDateRange(input: String, today: LocalDate): Pair<DateRange?, String> {
        // Today / Yesterday
        Regex("\\btoday\\b", RegexOption.IGNORE_CASE).find(input)?.let { m ->
            return toDateRange(today, today) to input.removeRange(m.range)
        }
        Regex("\\byesterday\\b", RegexOption.IGNORE_CASE).find(input)?.let { m ->
            val d = today.minusDays(1)
            return toDateRange(d, d) to input.removeRange(m.range)
        }

        // Last week / This week
        Regex("\\blast\\s+week\\b", RegexOption.IGNORE_CASE).find(input)?.let { m ->
            val end = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusDays(1)
            val start = end.minusDays(6)
            return toDateRange(start, end) to input.removeRange(m.range)
        }
        Regex("\\bthis\\s+week\\b", RegexOption.IGNORE_CASE).find(input)?.let { m ->
            val start = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            return toDateRange(start, today) to input.removeRange(m.range)
        }

        // Last month / This month
        Regex("\\blast\\s+month\\b", RegexOption.IGNORE_CASE).find(input)?.let { m ->
            val ym = YearMonth.from(today).minusMonths(1)
            return toDateRange(ym.atDay(1), ym.atEndOfMonth()) to input.removeRange(m.range)
        }
        Regex("\\bthis\\s+month\\b", RegexOption.IGNORE_CASE).find(input)?.let { m ->
            val ym = YearMonth.from(today)
            return toDateRange(ym.atDay(1), ym.atEndOfMonth()) to input.removeRange(m.range)
        }

        // Last year / This year
        Regex("\\blast\\s+year\\b", RegexOption.IGNORE_CASE).find(input)?.let { m ->
            val y = today.year - 1
            return toDateRange(LocalDate.of(y, 1, 1), LocalDate.of(y, 12, 31)) to input.removeRange(m.range)
        }
        Regex("\\bthis\\s+year\\b", RegexOption.IGNORE_CASE).find(input)?.let { m ->
            val y = today.year
            return toDateRange(LocalDate.of(y, 1, 1), LocalDate.of(y, 12, 31)) to input.removeRange(m.range)
        }

        // Seasons: "last summer", "last winter", "this spring", "fall 2024"
        Regex("\\b(last|this)\\s+(spring|summer|autumn|fall|winter)\\b", RegexOption.IGNORE_CASE)
            .find(input)?.let { m ->
                val rel = m.groupValues[1].lowercase()
                val season = m.groupValues[2].lowercase()
                val range = resolveSeason(season, isLast = rel == "last", today = today)
                return range to input.removeRange(m.range)
            }

        // Month + optional year: "in March 2025", "March 2025", "in July"
        val monthNames = MONTH_MAP.keys.joinToString("|")
        Regex("\\b(?:in\\s+)?($monthNames)(?:\\s+(20\\d{2}|19\\d{2}))?\\b", RegexOption.IGNORE_CASE)
            .find(input)?.let { m ->
                val month = MONTH_MAP[m.groupValues[1].lowercase()] ?: return null to input
                val explicitYear = m.groupValues[2].toIntOrNull()
                val year = explicitYear ?: if (month.value > today.monthValue) today.year - 1 else today.year
                val ym = YearMonth.of(year, month)
                return toDateRange(ym.atDay(1), ym.atEndOfMonth()) to input.removeRange(m.range)
            }

        // Standalone year: "in 2024"
        Regex("\\b(?:in\\s+)?(20\\d{2}|19\\d{2})\\b", RegexOption.IGNORE_CASE)
            .find(input)?.let { m ->
                val year = m.groupValues[1].toInt()
                return toDateRange(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31)) to input.removeRange(m.range)
            }

        return null to input
    }

    private fun resolveSeason(season: String, isLast: Boolean, today: LocalDate): DateRange {
        val (startMonth, endMonth) = when (season) {
            "spring" -> Month.MARCH to Month.MAY
            "summer" -> Month.JUNE to Month.AUGUST
            "autumn", "fall" -> Month.SEPTEMBER to Month.NOVEMBER
            else -> Month.DECEMBER to Month.FEBRUARY
        }

        if (season == "winter") {
            val baseYear = if (isLast) {
                if (today.monthValue >= 3) today.year - 1 else today.year - 2
            } else {
                if (today.monthValue == 12) today.year else today.year - 1
            }
            val start = LocalDate.of(baseYear, Month.DECEMBER, 1)
            val endYm = YearMonth.of(baseYear + 1, Month.FEBRUARY)
            return toDateRange(start, endYm.atEndOfMonth())
        }

        var year = today.year
        if (isLast && today.monthValue <= endMonth.value) {
            year -= 1
        }
        val start = LocalDate.of(year, startMonth, 1)
        val end = YearMonth.of(year, endMonth).atEndOfMonth()
        return toDateRange(start, end)
    }

    private fun toDateRange(startDate: LocalDate, endDate: LocalDate): DateRange {
        val startMillis = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMillis = endDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
        return DateRange(startMillis, endMillis)
    }

    companion object {
        private val MONTH_MAP = mapOf(
            "january" to Month.JANUARY,
            "jan" to Month.JANUARY,
            "february" to Month.FEBRUARY,
            "feb" to Month.FEBRUARY,
            "march" to Month.MARCH,
            "mar" to Month.MARCH,
            "april" to Month.APRIL,
            "apr" to Month.APRIL,
            "may" to Month.MAY,
            "june" to Month.JUNE,
            "jun" to Month.JUNE,
            "july" to Month.JULY,
            "jul" to Month.JULY,
            "august" to Month.AUGUST,
            "aug" to Month.AUGUST,
            "september" to Month.SEPTEMBER,
            "sep" to Month.SEPTEMBER,
            "sept" to Month.SEPTEMBER,
            "october" to Month.OCTOBER,
            "oct" to Month.OCTOBER,
            "november" to Month.NOVEMBER,
            "nov" to Month.NOVEMBER,
            "december" to Month.DECEMBER,
            "dec" to Month.DECEMBER,
        )

        private val STOP_WORDS = setOf(
            "the", "a", "an", "my", "our", "me", "us", "sun", "beach", "sunset", "photo", "photos",
            "picture", "pictures", "summer", "winter", "spring", "fall", "autumn",
        )
    }
}
