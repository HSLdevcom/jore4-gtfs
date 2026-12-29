package fi.hsl.jore4.gtfs.graphql.converter

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

/**
 * Tests the `jsonb` scalar. It accepts any JSON value, so there is no malformed input to reject.
 */
class JsonNodeScalarConverterTest {
    private val converter = JsonNodeScalarConverter()

    @Test
    fun `nested objects, arrays and nulls survive in both directions`() {
        val json = """{"a":{"b":[1,null,"c",true,1.5]},"d":null}"""

        val node = converter.toScalar(wireValue(json))

        assertEquals(jsonTree(json), node)
        assertEquals(jsonTree(json), asJsonTree(converter.toJson(node)))
    }

    @Test
    fun `text is kept as a text and not parsed as JSON`() {
        assertEquals(jsonTree("\"[1]\""), converter.toScalar("[1]"))
    }
}
