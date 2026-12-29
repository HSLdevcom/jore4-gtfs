package fi.hsl.jore4.gtfs.graphql.converter

import com.expediagroup.graphql.client.converter.ScalarConverter

/**
 * Converts the `float8` scalar. The value is a JSON number, or the same number as a string.
 *
 * A value that is not a number is rejected with an [IllegalArgumentException].
 */
class DoubleScalarConverter : ScalarConverter<Double> {
    override fun toJson(value: Double): Any = value

    override fun toScalar(rawValue: Any): Double = toBigDecimal(rawValue, "float8").toDouble()
}
