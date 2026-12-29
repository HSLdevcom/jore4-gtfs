package fi.hsl.jore4.gtfs.util

import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import kotlin.test.assertEquals

/**
 * Tests the conversions between date-times and the time zone of Jore4.
 */
class HelsinkiTimeTest {
    @Test
    fun `zone is Europe Helsinki`() {
        assertEquals(ZoneId.of("Europe/Helsinki"), HELSINKI_ZONE)
    }

    @Test
    fun `instant in winter gets the winter offset`() {
        assertEquals(
            OffsetDateTime.parse("2026-01-15T10:00:00+02:00"),
            OffsetDateTime.parse("2026-01-15T08:00:00Z").toHelsinkiTime()
        )
    }

    @Test
    fun `instant in summer gets the summer offset`() {
        assertEquals(
            OffsetDateTime.parse("2026-07-01T12:34:56.123456+03:00"),
            OffsetDateTime.parse("2026-07-01T09:34:56.123456Z").toHelsinkiTime()
        )
    }

    @Test
    fun `instant given in another offset keeps the instant and can move to the next day`() {
        assertEquals(
            OffsetDateTime.parse("2026-01-16T04:00:00+02:00"),
            OffsetDateTime.parse("2026-01-15T21:00:00-05:00").toHelsinkiTime()
        )
    }

    @Test
    fun `local time in winter is read with the winter offset`() {
        assertEquals(
            OffsetDateTime.parse("2026-01-15T08:00:00+02:00"),
            LocalDateTime.parse("2026-01-15T08:00:00").atHelsinkiTime()
        )
    }

    @Test
    fun `local time in summer is read with the summer offset`() {
        assertEquals(
            OffsetDateTime.parse("2026-07-01T08:00:00+03:00"),
            LocalDateTime.parse("2026-07-01T08:00:00").atHelsinkiTime()
        )
    }

    @Test
    fun `local time skipped in spring moves forward by the length of the gap`() {
        assertEquals(
            OffsetDateTime.parse("2026-03-29T04:30:00+03:00"),
            LocalDateTime.parse("2026-03-29T03:30:00").atHelsinkiTime()
        )
    }

    @Test
    fun `local time that happens twice in autumn takes the earlier offset`() {
        assertEquals(
            OffsetDateTime.parse("2026-10-25T03:30:00+03:00"),
            LocalDateTime.parse("2026-10-25T03:30:00").atHelsinkiTime()
        )
    }

    @Test
    fun `local date-time of an instant is the one the Helsinki clocks show`() {
        assertEquals(
            LocalDateTime.parse("2026-07-01T12:00:00"),
            OffsetDateTime.parse("2026-07-01T09:00:00Z").toHelsinkiLocalDateTime()
        )
        assertEquals(
            LocalDateTime.parse("2026-01-16T01:00:00"),
            OffsetDateTime.parse("2026-01-15T23:00:00Z").toHelsinkiLocalDateTime()
        )
    }
}
