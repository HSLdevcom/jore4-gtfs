package fi.hsl.jore4.gtfs.graphql.converter

import java.math.BigDecimal
import java.math.BigInteger
import java.util.UUID

private val UUID_PATTERN = Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")

/**
 * Returns the raw value of a scalar as a string.
 *
 * @param[rawValue] The value that the GraphQL client read from the response
 * @param[scalar] The name of the scalar, for the error message
 * @throws IllegalArgumentException when the value is not a string
 */
internal fun requireText(
    rawValue: Any,
    scalar: String
): String =
    rawValue as? String
        ?: throw IllegalArgumentException("A $scalar value must be a string, but it is a ${describe(rawValue)}")

/**
 * Reads a UUID in the standard form of 36 characters. [UUID.fromString] alone also accepts shorter groups.
 *
 * @throws IllegalArgumentException when the text is not in that form
 */
internal fun parseUuid(text: String): UUID {
    require(UUID_PATTERN.matches(text)) { "Not a UUID: '$text'" }
    return UUID.fromString(text)
}

/**
 * Reads a number that arrives as any type of JSON number or as a string, without losing precision.
 *
 * @param[rawValue] The value that the GraphQL client read from the response
 * @param[scalar] The name of the scalar, for the error message
 * @throws IllegalArgumentException when the value is not a finite number
 */
internal fun toBigDecimal(
    rawValue: Any,
    scalar: String
): BigDecimal =
    try {
        when (rawValue) {
            is BigDecimal -> rawValue

            is BigInteger -> BigDecimal(rawValue)

            is Byte, is Short, is Int, is Long -> BigDecimal.valueOf((rawValue as Number).toLong())

            // The shortest text that gives the same number back, so 1.5 does not become 1.5000000000000000444.
            is Float, is Double -> BigDecimal(rawValue.toString())

            is String -> BigDecimal(rawValue)

            else -> throw NumberFormatException()
        }
    } catch (_: NumberFormatException) {
        throw IllegalArgumentException("A $scalar value must be a number, but it is ${describe(rawValue)}")
    }

/**
 * Reads a whole number that arrives as any type of JSON number or as a string.
 *
 * @param[rawValue] The value that the GraphQL client read from the response
 * @param[scalar] The name of the scalar, for the error message
 * @throws IllegalArgumentException when the value is not a whole number, or has more than a thousand digits
 */
internal fun toBigInteger(
    rawValue: Any,
    scalar: String
): BigInteger {
    val number = toBigDecimal(rawValue, scalar)
    // Keeps a huge exponent, such as 1e999999999, from being written out as digits. It is checked first and
    // counted as a Long, because the exponent can be at the limit of Int, where the arithmetic of the scale
    // overflows.
    require(number.precision().toLong() - number.scale() <= MAX_WHOLE_NUMBER_DIGITS) {
        "A $scalar value must have at most $MAX_WHOLE_NUMBER_DIGITS digits"
    }
    require(number.signum() == 0 || number.stripTrailingZeros().scale() <= 0) {
        "A $scalar value must be a whole number, but it is $number"
    }
    return number.toBigIntegerExact()
}

/**
 * Reads a whole number that must be in a range.
 *
 * @param[rawValue] The value that the GraphQL client read from the response
 * @param[scalar] The name of the scalar, for the error message
 * @param[range] The smallest and the largest value that is accepted
 * @throws IllegalArgumentException when the value is not a whole number in the range
 */
internal fun toWholeNumberIn(
    rawValue: Any,
    scalar: String,
    range: LongRange
): Long {
    val number = toBigInteger(rawValue, scalar)
    require(number >= BigInteger.valueOf(range.first) && number <= BigInteger.valueOf(range.last)) {
        "A $scalar value must be between ${range.first} and ${range.last}, but it is $number"
    }
    return number.toLong()
}

/**
 * Describes a rejected value for an error message: a short text as it is, anything else by its type.
 */
private fun describe(rawValue: Any): String =
    when (rawValue) {
        is String -> "the text '${rawValue.take(MAX_DESCRIBED_LENGTH)}'"
        is Number, is Boolean -> "$rawValue"
        else -> rawValue::class.simpleName ?: "value of another type"
    }

private const val MAX_DESCRIBED_LENGTH = 40

private const val MAX_WHOLE_NUMBER_DIGITS = 1000
