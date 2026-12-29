package fi.hsl.jore4.gtfs.graphql.converter

import org.geojson.LngLatAlt
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class StopRegistryCoordinatesScalarConverterTest {
    private val converter = StopRegistryCoordinatesScalarConverter()

    @Test
    fun `coordinates of a point are read as a position`() {
        assertEquals(LngLatAlt(24.95667, 60.16946), converter.toScalar(wireValue("[24.95667,60.16946]")))
    }

    @Test
    fun `whole numbers are read as well`() {
        assertEquals(LngLatAlt(25.0, 60.0), converter.toScalar(wireValue("[25,60]")))
    }

    @Test
    fun `position is written as a longitude and a latitude with decimals`() {
        assertEquals("[24.95667,60.16946]", asJsonTree(converter.toJson(LngLatAlt(24.95667, 60.16946))).toString())
        assertEquals("[25.0,60.0]", asJsonTree(converter.toJson(LngLatAlt(25.0, 60.0))).toString())
    }

    @Test
    fun `position with an altitude is not written`() {
        assertFailsWith<IllegalArgumentException> { converter.toJson(LngLatAlt(24.95667, 60.16946, 7.5)) }
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            // no positions, one number, and an altitude
            "[]",
            "[24.93]",
            "[24.93,60.17,7.5]",
            // not numbers
            """["24.93","60.17"]""",
            "[24.93,null]",
            // a line string, a polygon and a multipolygon
            "[[24.93,60.17],[24.94,60.18]]",
            "[[[24.93,60.17],[24.94,60.18],[24.95,60.17],[24.93,60.17]]]",
            "[[[[24.93,60.17],[24.94,60.18],[24.95,60.17],[24.93,60.17]]]]",
            // not an array
            """{"type":"Point","coordinates":[24.93,60.17]}""",
            """"24.93,60.17"""",
            "24.93"
        ]
    )
    fun `anything else than the coordinates of a point is rejected`(json: String) {
        assertFailsWith<IllegalArgumentException> { converter.toScalar(wireValue(json)) }
    }
}
