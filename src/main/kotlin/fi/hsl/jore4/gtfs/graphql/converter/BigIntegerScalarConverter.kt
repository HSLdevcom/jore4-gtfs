package fi.hsl.jore4.gtfs.graphql.converter

import com.expediagroup.graphql.client.converter.ScalarConverter
import java.math.BigInteger

/**
 * Converts the `stop_registry_BigInteger` scalar. The value is a JSON number, or the same number as a string.
 *
 * A value that is not a whole number is rejected with an [IllegalArgumentException].
 */
class BigIntegerScalarConverter : ScalarConverter<BigInteger> {
    override fun toJson(value: BigInteger): Any = value

    override fun toScalar(rawValue: Any): BigInteger = toBigInteger(rawValue, "big integer")
}
