package fi.hsl.jore4.gtfs.graphql.converter

import com.expediagroup.graphql.client.converter.ScalarConverter

/**
 * Converts the `smallint` scalar. The value is a JSON number, or the same number as a string.
 *
 * A value that is not a whole number in the range of [Short] is rejected with an [IllegalArgumentException].
 */
class ShortScalarConverter : ScalarConverter<Short> {
    override fun toJson(value: Short): Any = value

    override fun toScalar(rawValue: Any): Short = toWholeNumberIn(rawValue, "smallint", Short.MIN_VALUE..Short.MAX_VALUE.toLong()).toShort()
}
