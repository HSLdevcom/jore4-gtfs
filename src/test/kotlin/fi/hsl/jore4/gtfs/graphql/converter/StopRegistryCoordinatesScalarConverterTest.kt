package fi.hsl.jore4.gtfs.graphql.converter

import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

/**
 * Tests the two coordinate scalars of the stop registry.
 */
class StopRegistryCoordinatesScalarConverterTest {
    private val converter = StopRegistryCoordinatesScalarConverter()
    private val legacyConverter = StopRegistryLegacyCoordinatesScalarConverter()

    private val first = StopRegistryPosition(longitude = 24.93, latitude = 60.17)
    private val second = StopRegistryPosition(longitude = 24.94, latitude = 60.18)

    private val third = StopRegistryPosition(longitude = 24.95, latitude = 60.17)

    /**
     * Checks that the value is written back in the form it was read from, so rings and polygons are kept apart,
     * and that it holds the given positions, in order.
     */
    private fun assertBothWays(
        json: String,
        positions: List<StopRegistryPosition>
    ) {
        val value = converter.toScalar(wireValue(json))

        assertEquals(jsonTree(json), asJsonTree(converter.toJson(value)))
        assertEquals(converter.toScalar(wireValue(json)), value)
        assertEquals(positions.map { it.toString() }, POSITION.findAll(value.toString()).map { it.value }.toList())
    }

    private fun assertLegacyBothWays(
        json: String,
        positions: List<StopRegistryPosition>
    ) {
        val value = legacyConverter.toScalar(wireValue(json))

        assertEquals(StopRegistryLegacyCoordinates(positions), value)
        assertEquals(jsonTree(json), asJsonTree(legacyConverter.toJson(value)))
    }

    @Test
    fun `point is a flat pair`() {
        assertBothWays("[24.93,60.17]", listOf(first))
    }

    @Test
    fun `line string is a list of positions`() {
        assertBothWays("[[24.93,60.17],[24.94,60.18]]", listOf(first, second))
    }

    @Test
    fun `polygon with one ring is a list of rings`() {
        assertBothWays(
            "[[[24.93,60.17],[24.94,60.18],[24.95,60.17],[24.93,60.17]]]",
            listOf(first, second, third, first)
        )
    }

    @Test
    fun `polygon keeps its holes apart from the outer ring`() {
        assertBothWays(
            "[[[24.93,60.17],[24.94,60.18],[24.95,60.17],[24.93,60.17]]," +
                "[[24.94,60.17],[24.94,60.18],[24.95,60.17],[24.94,60.17]]]",
            listOf(first, second, third, first) +
                listOf(StopRegistryPosition(24.94, 60.17), second, third, StopRegistryPosition(24.94, 60.17))
        )
    }

    @Test
    fun `multipolygon is a list of polygons`() {
        assertBothWays(
            "[[[[24.93,60.17],[24.94,60.18],[24.95,60.17],[24.93,60.17]]," +
                "[[24.93,60.17],[24.94,60.18],[24.95,60.17],[24.93,60.17]]]," +
                "[[[24.95,60.17],[24.94,60.18],[24.93,60.17],[24.95,60.17]]]]",
            listOf(first, second, third, first, first, second, third, first, third, second, first, third)
        )
    }

    @Test
    fun `multipolygon with one polygon differs from that polygon`() {
        val ring = "[[24.93,60.17],[24.94,60.18],[24.95,60.17],[24.93,60.17]]"

        assertBothWays("[[$ring]]", listOf(first, second, third, first))
        assertNotEquals(converter.toScalar(wireValue("[$ring]")), converter.toScalar(wireValue("[[$ring]]")))
    }

    @Test
    fun `no positions is an empty list`() {
        assertBothWays("[]", emptyList())
        assertLegacyBothWays("[]", emptyList())
    }

    @Test
    fun `legacy form is always a list of positions`() {
        assertLegacyBothWays("[[24.93,60.17]]", listOf(first))
        assertLegacyBothWays("[[24.93,60.17],[24.94,60.18]]", listOf(first, second))
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "\"24.93,60.17\"",
            "{}",
            "[24.93]",
            "[24.93,60.17,5.0]",
            """["a","b"]""",
            "[null]",
            "[[[24.93]]]",
            "[[24.93,60.17],24.94]",
            "[[24.93,60.17],[[24.94,60.18]]]",
            "[[[24.93,60.17]],[24.94,60.18]]",
            "[[[[24.93,60.17],[24.94]]]]",
            """[[[[24.93,60.17]]],[[["a","b"]]]]""",
            "[[[[[24.93,60.17]]]]]"
        ]
    )
    fun `malformed coordinates are rejected`(json: String) {
        assertFailsWith<IllegalArgumentException> { converter.toScalar(wireValue(json)) }
    }

    @ParameterizedTest
    @ValueSource(strings = ["\"24.93,60.17\"", "{}", "[24.93,60.17]", "[[24.93]]", """[["a","b"]]"""])
    fun `malformed legacy coordinates are rejected`(json: String) {
        assertFailsWith<IllegalArgumentException> { legacyConverter.toScalar(wireValue(json)) }
    }

    private companion object {
        val POSITION = Regex("""StopRegistryPosition\([^)]*\)""")
    }
}
