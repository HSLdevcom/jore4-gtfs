package fi.hsl.jore4.gtfs.graphql.converter

import com.expediagroup.graphql.client.converter.ScalarConverter
import java.util.UUID

/**
 * Converts the `uuid` scalar. The value is a string in the standard form, such as
 * `123e4567-e89b-12d3-a456-426614174000`.
 *
 * Anything else is rejected with an [IllegalArgumentException].
 */
class UuidScalarConverter : ScalarConverter<UUID> {
    override fun toJson(value: UUID): Any = value.toString()

    override fun toScalar(rawValue: Any): UUID = parseUuid(requireText(rawValue, "uuid"))
}
