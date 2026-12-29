package fi.hsl.jore4.gtfs.graphql.converter

import com.expediagroup.graphql.client.converter.ScalarConverter
import java.time.Duration
import java.time.format.DateTimeParseException

/**
 * Converts the `interval` scalar to [Duration]. The value is a string in the ISO 8601 form, such as `PT8H30M`.
 * A time of day past midnight is more than 24 hours, such as `PT25H10M`.
 *
 * [Duration] of Java is used instead of the one of Kotlin, because Jackson does not support value classes.
 *
 * Anything else is rejected with an [IllegalArgumentException].
 */
class DurationScalarConverter : ScalarConverter<Duration> {
    override fun toJson(value: Duration): Any = value.toString()

    override fun toScalar(rawValue: Any): Duration =
        try {
            Duration.parse(requireText(rawValue, "interval"))
        } catch (exception: DateTimeParseException) {
            throw IllegalArgumentException("Not an interval in the ISO 8601 form: '$rawValue'", exception)
        }
}
