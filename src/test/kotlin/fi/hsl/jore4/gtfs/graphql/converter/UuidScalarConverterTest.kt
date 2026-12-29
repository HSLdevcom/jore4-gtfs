package fi.hsl.jore4.gtfs.graphql.converter

import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class UuidScalarConverterTest {
    private val converter = UuidScalarConverter()
    private val text = "6781bd06-08cf-489e-a2bb-be9a07b15752"

    @Test
    fun `uuid is read and written`() {
        assertEquals(UUID.fromString(text), converter.toScalar(text))
        assertEquals(text, converter.toJson(UUID.fromString(text)).toString())
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "not-a-uuid", "6781bd06-08cf-489e-a2bb", "6781bd06-08cf-489e-a2bb-be9a07b1575g"])
    fun `text that is not a uuid is rejected`(value: String) {
        assertFailsWith<IllegalArgumentException> { converter.toScalar(value) }
    }

    @Test
    fun `value that is not a text is rejected`() {
        assertFailsWith<IllegalArgumentException> { converter.toScalar(12) }
    }
}
