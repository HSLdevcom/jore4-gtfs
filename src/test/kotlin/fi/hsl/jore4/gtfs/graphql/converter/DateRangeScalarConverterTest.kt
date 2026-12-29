package fi.hsl.jore4.gtfs.graphql.converter

import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DateRangeScalarConverterTest {
    private val converter = DateRangeScalarConverter()

    private val start = LocalDate.of(2026, 1, 1)
    private val end = LocalDate.of(2027, 1, 1)

    private fun assertBothWays(
        literal: String,
        range: DateRange
    ) {
        assertEquals(range, converter.toScalar(literal))
        assertEquals(literal, converter.toJson(range))
    }

    @Test
    fun `inclusive lower and exclusive upper bound`() {
        assertBothWays(
            "[2026-01-01,2027-01-01)",
            DateRange.Between(DateRange.Bound(start, true), DateRange.Bound(end, false))
        )
    }

    @Test
    fun `exclusive lower and inclusive upper bound`() {
        assertBothWays(
            "(2026-01-01,2027-01-01]",
            DateRange.Between(DateRange.Bound(start, false), DateRange.Bound(end, true))
        )
    }

    @Test
    fun `open ends`() {
        assertBothWays("[2026-01-01,)", DateRange.Between(DateRange.Bound(start, true), null))
        assertBothWays("(,2027-01-01)", DateRange.Between(null, DateRange.Bound(end, false)))
        assertBothWays("(,)", DateRange.Between(null, null))
    }

    @Test
    fun `empty range`() {
        assertBothWays("empty", DateRange.Empty)
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "",
            "bad",
            "2026-01-01,2027-01-01",
            "[2026-01-01,2027-01-01",
            "[2026-01-01)",
            "[2026-01-01,2026-02-01,2026-03-01)",
            "[2026-13-01,2027-01-01)",
            "[x,y)"
        ]
    )
    fun `malformed range is rejected`(value: String) {
        assertFailsWith<IllegalArgumentException> { converter.toScalar(value) }
    }

    @Test
    fun `value that is not a text is rejected`() {
        assertFailsWith<IllegalArgumentException> { converter.toScalar(listOf("2026-01-01", "2027-01-01")) }
    }
}
