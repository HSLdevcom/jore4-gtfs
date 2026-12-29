package fi.hsl.jore4.gtfs.graphql.converter

import com.expediagroup.graphql.client.converter.ScalarConverter

/**
 * Converts the `bigint` scalar. The value is a JSON number, or the same number as a string.
 *
 * A value that is not a whole number in the range of [Long] is rejected with an [IllegalArgumentException].
 */
class LongScalarConverter : ScalarConverter<Long> {
    override fun toJson(value: Long): Any = value

    override fun toScalar(rawValue: Any): Long = toWholeNumberIn(rawValue, "bigint", Long.MIN_VALUE..Long.MAX_VALUE)
}
