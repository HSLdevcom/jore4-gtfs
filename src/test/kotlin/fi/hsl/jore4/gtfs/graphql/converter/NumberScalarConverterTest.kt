package fi.hsl.jore4.gtfs.graphql.converter

import org.junit.jupiter.api.Assertions.assertTimeoutPreemptively
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.math.BigInteger
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Tests the numeric scalars. A value can arrive as any type of JSON number or as a string.
 */
class NumberScalarConverterTest {
    @Test
    fun `smallint is read from a number and a string, and written`() {
        val converter = ShortScalarConverter()

        assertEquals(12.toShort(), converter.toScalar(wireValue("12")))
        assertEquals((-32768).toShort(), converter.toScalar("-32768"))
        assertEquals("12", converter.toJson(12).toString())
    }

    @Test
    fun `smallint rejects values out of range, fractions and other values`() {
        val converter = ShortScalarConverter()

        listOf<Any>(32768, -32769, 1.5, "1.5", "abc", "", true).forEach {
            assertFailsWith<IllegalArgumentException>("accepted $it") { converter.toScalar(it) }
        }
    }

    @Test
    fun `bigint keeps values beyond the precision of a double`() {
        val converter = LongScalarConverter()

        assertEquals(9007199254740993L, converter.toScalar(wireValue("9007199254740993")))
        assertEquals(9007199254740993L, converter.toScalar("9007199254740993"))
        assertEquals(7L, converter.toScalar(wireValue("7")))
        assertEquals("9007199254740993", converter.toJson(9007199254740993L).toString())
    }

    @Test
    fun `bigint rejects values out of range, fractions and other values`() {
        val converter = LongScalarConverter()

        listOf<Any>(BigInteger("9223372036854775808"), "9223372036854775808", 1.5, "abc", "", true).forEach {
            assertFailsWith<IllegalArgumentException>("accepted $it") { converter.toScalar(it) }
        }
    }

    @Test
    fun `float8 is read from any number and from a string, and written`() {
        val converter = DoubleScalarConverter()

        assertEquals(123.456, converter.toScalar(wireValue("123.456")))
        assertEquals(1e21, converter.toScalar(wireValue("1e+21")))
        assertEquals(100.0, converter.toScalar(wireValue("100")))
        assertEquals(1.5, converter.toScalar(BigDecimal("1.5")))
        assertEquals(1.5, converter.toScalar("1.5"))
        assertEquals("1.5", converter.toJson(1.5).toString())
    }

    @Test
    fun `float8 rejects values that are not numbers`() {
        val converter = DoubleScalarConverter()

        listOf<Any>("abc", "", true, emptyList<Any>()).forEach {
            assertFailsWith<IllegalArgumentException>("accepted $it") { converter.toScalar(it) }
        }
    }

    @Test
    fun `numeric keeps its precision and scale`() {
        val converter = BigDecimalScalarConverter()

        assertEquals(BigDecimal("123456789.123456789"), converter.toScalar("123456789.123456789"))
        assertEquals(BigDecimal("10.50"), converter.toScalar(BigDecimal("10.50")))
        assertEquals(BigDecimal("100"), converter.toScalar(wireValue("100")))
        assertEquals(BigDecimal("1.5"), converter.toScalar(wireValue("1.5")))
        assertEquals("123456789.123456789", converter.toJson(BigDecimal("123456789.123456789")).toString())
        assertEquals("10.50", converter.toJson(BigDecimal("10.50")).toString())
    }

    @Test
    fun `numeric rejects values that are not numbers`() {
        val converter = BigDecimalScalarConverter()

        listOf<Any>("abc", "", true, emptyMap<String, Any>()).forEach {
            assertFailsWith<IllegalArgumentException>("accepted $it") { converter.toScalar(it) }
        }
    }

    @Test
    fun `big integer is read from a number and a string, and written`() {
        val converter = BigIntegerScalarConverter()
        val large = BigInteger("123456789012345678901234567890")

        assertEquals(large, converter.toScalar(wireValue("123456789012345678901234567890")))
        assertEquals(large, converter.toScalar(large.toString()))
        assertEquals(BigInteger.valueOf(40), converter.toScalar(wireValue("40")))
        assertEquals(large.toString(), converter.toJson(large).toString())
    }

    @Test
    fun `whole number scalars reject an exponent at the limit of the number type`() {
        val bigInteger = BigIntegerScalarConverter()
        val bigint = LongScalarConverter()

        listOf<Any>("1E2147483647", BigDecimal("1E2147483647"), "10E2147483647", "-1E2147483647").forEach {
            assertTimeoutPreemptively(Duration.ofSeconds(10)) {
                assertFailsWith<IllegalArgumentException>("accepted $it") { bigInteger.toScalar(it) }
                assertFailsWith<IllegalArgumentException>("accepted $it") { bigint.toScalar(it) }
            }
        }
    }

    @Test
    fun `big integer rejects fractions and other values`() {
        val converter = BigIntegerScalarConverter()

        listOf<Any>(1.5, "1.5", "abc", "", true).forEach {
            assertFailsWith<IllegalArgumentException>("accepted $it") { converter.toScalar(it) }
        }
    }
}
