package fi.hsl.jore4.gtfs.graphql.converter

import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import java.time.Duration
import java.time.LocalDate
import java.time.OffsetDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Tests the date, date-time and interval scalars.
 */
class TemporalScalarConverterTest {
    private val dateConverter = LocalDateScalarConverter()
    private val dateTimeConverter = OffsetDateTimeScalarConverter()
    private val durationConverter = DurationScalarConverter()

    @Test
    fun `date is read and written`() {
        assertEquals(LocalDate.of(2026, 3, 29), dateConverter.toScalar("2026-03-29"))
        assertEquals("2026-03-29", dateConverter.toJson(LocalDate.of(2026, 3, 29)))
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "2026-3-9", "2026-02-30", "29.3.2026", "2026-03-29T00:00:00"])
    fun `malformed date is rejected`(value: String) {
        assertFailsWith<IllegalArgumentException> { dateConverter.toScalar(value) }
    }

    @ParameterizedTest
    @CsvSource(
        // timestamptz, as Hasura answers it, in summer and in winter
        "2026-07-01T09:34:56.123456+00:00, 2026-07-01T12:34:56.123456+03:00",
        "2026-01-15T06:00:00+00:00, 2026-01-15T08:00:00+02:00",
        // another offset
        "2026-01-15T21:00:00-05:00, 2026-01-16T04:00:00+02:00",
        // stop_registry_DateTime, an offset without a colon
        "2026-07-01T12:34:56.123+0300, 2026-07-01T12:34:56.123+03:00",
        "2026-01-15T07:00:00.000+0100, 2026-01-15T08:00:00+02:00",
        // timestamp, without an offset, is in UTC
        "2026-07-01T09:34:56.123456, 2026-07-01T12:34:56.123456+03:00",
        "2026-01-15T06:00:00, 2026-01-15T08:00:00+02:00"
    )
    fun `date-time is read in Helsinki time`(
        wire: String,
        expected: String
    ) {
        assertEquals(OffsetDateTime.parse(expected), dateTimeConverter.toScalar(wire))
    }

    @ParameterizedTest
    @CsvSource(
        "2026-07-01T12:34:56.123456+03:00, 2026-07-01T09:34:56.123456Z",
        "2026-01-15T08:00:00+02:00, 2026-01-15T06:00:00Z",
        "2026-01-15T01:00:00-05:00, 2026-01-15T06:00:00Z",
        "2026-01-15T06:00:00Z, 2026-01-15T06:00:00Z"
    )
    fun `date-time is written in UTC`(
        value: String,
        expected: String
    ) {
        assertEquals(expected, dateTimeConverter.toJson(OffsetDateTime.parse(value)))
    }

    @Test
    fun `date-time that is written is read back as the same instant`() {
        val value = OffsetDateTime.parse("2026-07-01T12:34:56.123456+03:00")

        assertEquals(value, dateTimeConverter.toScalar(dateTimeConverter.toJson(value)))
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "not-a-date", "2026-07-01", "2026-13-01T00:00:00", "2026-07-01T12:00:00+3"])
    fun `malformed date-time is rejected`(value: String) {
        assertFailsWith<IllegalArgumentException> { dateTimeConverter.toScalar(value) }
    }

    @ParameterizedTest
    @ValueSource(strings = ["P1DT2H3M4.5S", "PT26H15M", "PT0S", "PT-1H", "PT4.5S"])
    fun `interval is read, and written back in a form with the same length`(wire: String) {
        val duration = durationConverter.toScalar(wire)

        assertEquals(Duration.parse(wire), duration)
        assertEquals(duration, Duration.parse(durationConverter.toJson(duration).toString()))
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "bad", "08:30:00", "1 day"])
    fun `malformed interval is rejected`(value: String) {
        assertFailsWith<IllegalArgumentException> { durationConverter.toScalar(value) }
    }

    @Test
    fun `values that are not texts are rejected`() {
        assertFailsWith<IllegalArgumentException> { dateConverter.toScalar(20260329) }
        assertFailsWith<IllegalArgumentException> { dateTimeConverter.toScalar(1767225600) }
        assertFailsWith<IllegalArgumentException> { durationConverter.toScalar(60) }
    }
}
