package fi.hsl.jore4.gtfs.graphql.converter

import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Tests the PostgreSQL array scalars, which are written and read as array literals.
 */
class ArrayScalarConverterTest {
    private val intConverter = Int4ArrayScalarConverter()
    private val textConverter = TextArrayScalarConverter()
    private val uuidConverter = UuidArrayScalarConverter()

    // The literal as PostgreSQL writes it for the elements below.
    private val textLiteral = """{a,"b c","d,e","f\"g","h\\i",NULL,"NULL","","{x}"}"""
    private val texts = listOf("a", "b c", "d,e", "f\"g", "h\\i", null, "NULL", "", "{x}")

    private val uuid = UUID.fromString("3f2504e0-4f89-11d3-9a0c-0305e82c3301")

    @Test
    fun `integer array is read and written, with null elements`() {
        assertEquals(Int4Array(listOf(1, null, -3)), intConverter.toScalar("{1,NULL,-3}"))
        assertEquals("{1,NULL,-3}", intConverter.toJson(Int4Array(listOf(1, null, -3))))
    }

    @Test
    fun `text array is read with quotes, escapes and null elements`() {
        assertEquals(TextArray(texts), textConverter.toScalar(textLiteral))
    }

    @Test
    fun `text array is written with quotes and escapes where needed`() {
        assertEquals(textLiteral, textConverter.toJson(TextArray(texts)))
    }

    @Test
    fun `null word is quoted in any case and read as null only without quotes`() {
        assertEquals(TextArray(listOf(null, "null")), textConverter.toScalar("""{null,"null"}"""))
        assertEquals("""{"null"}""", textConverter.toJson(TextArray(listOf("null"))))
    }

    @Test
    fun `uuid array is read and written, with null elements`() {
        val literal = "{$uuid,NULL}"

        assertEquals(UuidArray(listOf(uuid, null)), uuidConverter.toScalar(literal))
        assertEquals(literal, uuidConverter.toJson(UuidArray(listOf(uuid, null))))
    }

    @Test
    fun `empty arrays are read and written`() {
        assertEquals(Int4Array(emptyList()), intConverter.toScalar("{}"))
        assertEquals(TextArray(emptyList()), textConverter.toScalar("{}"))
        assertEquals(UuidArray(emptyList()), uuidConverter.toScalar("{}"))
        assertEquals("{}", intConverter.toJson(Int4Array(emptyList())))
        assertEquals("{}", textConverter.toJson(TextArray(emptyList())))
        assertEquals("{}", uuidConverter.toJson(UuidArray(emptyList())))
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "a,b", "{a", "a}", "{\"a}", "{a,}", "{a,,b}", "{\"a\"b}", "{a}b"])
    fun `malformed text array is rejected`(value: String) {
        assertFailsWith<IllegalArgumentException> { textConverter.toScalar(value) }
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "1,2", "{1", "{a}", "{1.5}", "{1,,2}", "{3000000000}"])
    fun `malformed integer array is rejected`(value: String) {
        assertFailsWith<IllegalArgumentException> { intConverter.toScalar(value) }
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "{abc}", "{3f2504e0-4f89-11d3-9a0c}", "3f2504e0-4f89-11d3-9a0c-0305e82c3301"])
    fun `malformed uuid array is rejected`(value: String) {
        assertFailsWith<IllegalArgumentException> { uuidConverter.toScalar(value) }
    }

    @Test
    fun `JSON list instead of a literal is rejected`() {
        assertFailsWith<IllegalArgumentException> { intConverter.toScalar(listOf(1, 2)) }
        assertFailsWith<IllegalArgumentException> { textConverter.toScalar(listOf("a")) }
        assertFailsWith<IllegalArgumentException> { uuidConverter.toScalar(listOf(uuid.toString())) }
    }
}
