package fi.hsl.jore4.gtfs.graphql.converter

import com.expediagroup.graphql.client.converter.ScalarConverter

/**
 * Converts the `stop_registry_Coordinates` scalar of the stop registry.
 *
 * The value is a JSON array in the form of the `coordinates` member of GeoJSON. How deep the arrays are nested
 * tells the type of the geometry:
 * - `[24.93, 60.17]`: a point, as longitude and latitude;
 * - `[[24.93, 60.17], [24.94, 60.18]]`: a line string, as a list of positions;
 * - `[[[24.93, 60.17], …], [[24.94, 60.17], …]]`: a polygon, as a list of rings (the outer ring, then the holes);
 * - `[[[[24.93, 60.17], …]], [[[24.95, 60.17], …]]]`: a multipolygon, as a list of polygons;
 * - `[]`: no positions.
 *
 * The same forms are written back. Anything else is rejected with an [IllegalArgumentException]: other values
 * than arrays, an empty array inside an array, arrays that are nested deeper or unevenly, and positions that are
 * not two numbers.
 */
class StopRegistryCoordinatesScalarConverter : ScalarConverter<StopRegistryCoordinates> {
    override fun toJson(value: StopRegistryCoordinates): Any =
        when (value) {
            is StopRegistryCoordinates.Empty -> emptyList<Any>()
            is StopRegistryCoordinates.Point -> writePosition(value.position)
            is StopRegistryCoordinates.LineString -> value.positions.map(::writePosition)
            is StopRegistryCoordinates.Polygon -> writeRings(value)
            is StopRegistryCoordinates.MultiPolygon -> value.polygons.map(::writeRings)
        }

    override fun toScalar(rawValue: Any): StopRegistryCoordinates {
        require(rawValue is List<*>) { "Stop registry coordinates must be a JSON array" }
        if (rawValue.isEmpty()) {
            return StopRegistryCoordinates.Empty
        }

        return when (nestingDepth(rawValue)) {
            POINT_DEPTH -> StopRegistryCoordinates.Point(readPosition(rawValue))
            LINE_STRING_DEPTH -> StopRegistryCoordinates.LineString(readPositions(rawValue))
            POLYGON_DEPTH -> readPolygon(rawValue)
            MULTI_POLYGON_DEPTH -> StopRegistryCoordinates.MultiPolygon(rawValue.map(::readPolygon))
            else -> throw IllegalArgumentException("Stop registry coordinates are nested too deep")
        }
    }

    /**
     * Counts the arrays from the value down to its first number, following the first element of each array.
     */
    private fun nestingDepth(rawValue: Any?): Int =
        if (rawValue is List<*> && rawValue.isNotEmpty()) 1 + nestingDepth(rawValue.first()) else 0

    private fun readPolygon(rawValue: Any?): StopRegistryCoordinates.Polygon {
        require(rawValue is List<*>) { "A polygon must be a JSON array of rings" }
        return StopRegistryCoordinates.Polygon(rawValue.map(::readPositions))
    }

    private fun readPositions(rawValue: Any?): List<StopRegistryPosition> {
        require(rawValue is List<*>) { "A list of positions must be a JSON array" }
        return rawValue.map(::readPosition)
    }

    private fun writeRings(polygon: StopRegistryCoordinates.Polygon): List<List<List<Double>>> =
        polygon.rings.map { ring -> ring.map(::writePosition) }

    private companion object {
        const val POINT_DEPTH = 1
        const val LINE_STRING_DEPTH = 2
        const val POLYGON_DEPTH = 3
        const val MULTI_POLYGON_DEPTH = 4
    }
}

/**
 * Reads a position from a JSON array of two numbers, the longitude and the latitude.
 *
 * @throws IllegalArgumentException when the value is anything else
 */
internal fun readPosition(rawValue: Any?): StopRegistryPosition {
    require(rawValue is List<*> && rawValue.size == 2 && rawValue.all { it is Number }) {
        "A position must be a JSON array of a longitude and a latitude"
    }
    val (longitude, latitude) = rawValue.map { (it as Number).toDouble() }
    return StopRegistryPosition(longitude, latitude)
}

/**
 * Writes a position as a list of two numbers, the longitude and the latitude.
 */
internal fun writePosition(position: StopRegistryPosition): List<Double> = listOf(position.longitude, position.latitude)
