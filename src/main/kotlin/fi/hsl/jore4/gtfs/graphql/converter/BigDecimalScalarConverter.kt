package fi.hsl.jore4.gtfs.graphql.converter

import com.expediagroup.graphql.client.converter.ScalarConverter
import java.math.BigDecimal

/**
 * Converts the `numeric` and `stop_registry_BigDecimal` scalars. The value is a JSON number, or the same number
 * as a string. No precision is lost in either direction.
 *
 * A value that is not a number is rejected with an [IllegalArgumentException].
 */
class BigDecimalScalarConverter : ScalarConverter<BigDecimal> {
    override fun toJson(value: BigDecimal): Any = value

    override fun toScalar(rawValue: Any): BigDecimal = toBigDecimal(rawValue, "numeric")
}
