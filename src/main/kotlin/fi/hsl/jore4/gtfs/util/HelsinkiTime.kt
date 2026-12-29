package fi.hsl.jore4.gtfs.util

import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId

/**
 * The time zone of all date-times in Jore4. The database holds its date-times in this zone, and the service
 * handles them in it as well, in both directions.
 */
val HELSINKI_ZONE: ZoneId = ZoneId.of("Europe/Helsinki")

/**
 * Returns the same instant with the offset that is in use in [HELSINKI_ZONE] at that instant: +02:00 in winter
 * time and +03:00 in summer time.
 */
fun OffsetDateTime.toHelsinkiTime(): OffsetDateTime = atZoneSameInstant(HELSINKI_ZONE).toOffsetDateTime()

/**
 * Reads a date-time that has no offset as local time in [HELSINKI_ZONE].
 *
 * A local time that happens twice when summer time ends takes the earlier offset (+03:00). A local time that is
 * skipped when summer time starts moves forward by the length of the gap.
 */
fun LocalDateTime.atHelsinkiTime(): OffsetDateTime = atZone(HELSINKI_ZONE).toOffsetDateTime()

/**
 * Returns the local date-time that the clocks in [HELSINKI_ZONE] show at this instant. This is the way back from
 * [atHelsinkiTime], used when a date-time is written without an offset.
 */
fun OffsetDateTime.toHelsinkiLocalDateTime(): LocalDateTime = atZoneSameInstant(HELSINKI_ZONE).toLocalDateTime()
