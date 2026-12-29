package fi.hsl.jore4.gtfs.graphql.converter

import org.geojson.LineString
import org.geojson.Point
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

/**
 * Tests the `geography` and `geometry` scalars with GeoJSON in the form Hasura answers it.
 */
class GeoJsonScalarConverterTest {
    private val converter = GeoJsonScalarConverter()

    private val crsName = "urn:ogc:def:crs:EPSG::4326"
    private val crs = """"crs":{"type":"name","properties":{"name":"$crsName"}}"""

    @Test
    fun `point with altitude is read and written back`() {
        val json = """{"type":"Point",$crs,"coordinates":[24.9384,60.1699,7.5]}"""

        val point = assertIs<Point>(converter.toScalar(wireValue(json)))

        assertEquals(24.9384, point.coordinates.longitude)
        assertEquals(60.1699, point.coordinates.latitude)
        assertEquals(7.5, point.coordinates.altitude)
        assertEquals(crsName, point.crs.properties["name"])
        assertEquals(jsonTree(json), asJsonTree(converter.toJson(point)))
    }

    @Test
    fun `point without altitude is written back without one`() {
        val json = """{"type":"Point",$crs,"coordinates":[24.9384,60.1699]}"""

        val point = assertIs<Point>(converter.toScalar(wireValue(json)))

        assertEquals(jsonTree(json), asJsonTree(converter.toJson(point)))
    }

    @Test
    fun `point without crs is written back without one`() {
        val json = """{"type":"Point","coordinates":[24.9384,60.1699]}"""

        val point = assertIs<Point>(converter.toScalar(wireValue(json)))

        assertEquals(jsonTree(json), asJsonTree(converter.toJson(point)))
    }

    @Test
    fun `line string is read and written back`() {
        val json =
            """{"type":"LineString",$crs,"coordinates":[[24.9384,60.1699,7.5],[24.9414,60.1719,8.25]]}"""

        val line = assertIs<LineString>(converter.toScalar(wireValue(json)))

        assertEquals(listOf(7.5, 8.25), line.coordinates.map { it.altitude })
        assertEquals(crsName, line.crs.properties["name"])
        assertEquals(jsonTree(json), asJsonTree(converter.toJson(line)))
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "\"POINT(24.9384 60.1699)\"",
            "[24.9384,60.1699]",
            "{}",
            """{"coordinates":[24.9384,60.1699]}""",
            """{"type":"Circle","coordinates":[24.9384,60.1699]}""",
            """{"type":"Point","coordinates":"here"}"""
        ]
    )
    fun `value that is not a GeoJSON object is rejected`(json: String) {
        assertFailsWith<IllegalArgumentException> { converter.toScalar(wireValue(json)) }
    }
}
