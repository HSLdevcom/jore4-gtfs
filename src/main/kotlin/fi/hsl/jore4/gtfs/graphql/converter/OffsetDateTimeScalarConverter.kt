package fi.hsl.jore4.gtfs.graphql.converter

import com.expediagroup.graphql.client.converter.ScalarConverter
import fi.hsl.jore4.gtfs.util.toHelsinkiTime
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.chrono.IsoChronology
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle

/**
 * Converts the date-time scalars `timestamptz`, `timestamp` and `stop_registry_DateTime`. One converter serves
 * all three, because the generated client has one converter for each Kotlin type.
 *
 * A value that is read is always returned in the `Europe/Helsinki` time zone:
 * - `timestamptz` has an offset with a colon, such as `2026-01-15T10:00:00+00:00`, and any number of decimals
 *   in the seconds;
 * - `stop_registry_DateTime` has an offset without a colon, such as `2026-01-15T11:00:00.000+0100`;
 * - `timestamp` has no offset, such as `2026-01-15T10:00:00`, and is read as UTC. The `timestamp` columns are
 *   those of the stop database, where the stop registry stores its date-times in UTC.
 *
 * A value is written in UTC, such as `2026-01-15T10:00:00Z`, which all three scalars accept. PostgreSQL ignores
 * the offset of a `timestamp` input, so the local time it stores is the UTC time.
 *
 * Anything else is rejected with an [IllegalArgumentException].
 */
class OffsetDateTimeScalarConverter : ScalarConverter<OffsetDateTime> {
    override fun toJson(value: OffsetDateTime): Any =
        value.withOffsetSameInstant(ZoneOffset.UTC).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)

    override fun toScalar(rawValue: Any): OffsetDateTime =
        try {
            val text = requireText(rawValue, "date-time")
            when (val parsed = FORMAT.parseBest(text, OffsetDateTime::from, LocalDateTime::from)) {
                is OffsetDateTime -> parsed.toHelsinkiTime()
                else -> LocalDateTime.from(parsed).atOffset(ZoneOffset.UTC).toHelsinkiTime()
            }
        } catch (exception: DateTimeParseException) {
            throw IllegalArgumentException("Not a date-time: '$rawValue'", exception)
        }

    private companion object {
        /**
         * A local date-time, followed by nothing, by an offset with a colon (or `Z`), or by an offset without a
         * colon. Dates that do not exist, such as the 30th of February, are not accepted.
         */
        val FORMAT: DateTimeFormatter =
            DateTimeFormatterBuilder()
                .append(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                .appendPattern("[XXX][XX]")
                .toFormatter()
                .withChronology(IsoChronology.INSTANCE)
                .withResolverStyle(ResolverStyle.STRICT)
    }
}
