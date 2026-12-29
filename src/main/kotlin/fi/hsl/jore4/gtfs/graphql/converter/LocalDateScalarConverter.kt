package fi.hsl.jore4.gtfs.graphql.converter

import com.expediagroup.graphql.client.converter.ScalarConverter
import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * Converts the `date` and `stop_registry_LocalDate` scalars. The value is a string in the form `yyyy-MM-dd`.
 *
 * Anything else is rejected with an [IllegalArgumentException].
 */
class LocalDateScalarConverter : ScalarConverter<LocalDate> {
    override fun toJson(value: LocalDate): Any = value.toString()

    override fun toScalar(rawValue: Any): LocalDate =
        try {
            LocalDate.parse(requireText(rawValue, "date"))
        } catch (exception: DateTimeParseException) {
            throw IllegalArgumentException("Not a date in the form yyyy-MM-dd: '$rawValue'", exception)
        }
}
